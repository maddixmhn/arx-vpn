import java.io.FileInputStream
import groovy.json.JsonSlurper
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        FileInputStream(keystorePropertiesFile).use { load(it) }
    }
}
val hasReleaseKeystore = keystorePropertiesFile.exists()

// Internal synthetic-input QA only. Ordinary full/play release and debug builds
// never resolve the Firebase SDK or read the private test config.
val analyticsQaRequested = providers.gradleProperty("arxAnalyticsQa").orNull == "true"
val analyticsQaPackage = "app.arx.vpn.analyticsqa"
val analyticsQaResources: Map<String, String>? = if (analyticsQaRequested) {
    val configPath = providers.environmentVariable("ARX_FIREBASE_QA_CONFIG").orNull
        ?: error("Analytics QA requires ARX_FIREBASE_QA_CONFIG pointing to its separate app config outside the checkout.")
    val config = file(configPath).canonicalFile
    require(config.isFile && !config.toPath().startsWith(rootProject.projectDir.canonicalFile.toPath())) {
        "Provide the Analytics QA config outside the repository."
    }
    val document = runCatching { JsonSlurper().parse(config) as? Map<*, *> }.getOrNull()
        ?: error("Invalid Analytics QA Firebase configuration.")
    val projectInfo = document["project_info"] as? Map<*, *> ?: error("Missing Firebase project information.")
    val clients = (document["client"] as? List<*>)?.mapNotNull { it as? Map<*, *> }.orEmpty()
    val client = clients.singleOrNull { item ->
        val info = item["client_info"] as? Map<*, *>
        (info?.get("android_client_info") as? Map<*, *>)?.get("package_name") == analyticsQaPackage
    } ?: error("Firebase configuration must contain exactly one Android client for the separate Analytics QA package.")
    val info = client["client_info"] as? Map<*, *> ?: error("Missing Firebase QA app information.")
    val appId = info["mobilesdk_app_id"] as? String ?: error("Missing Firebase QA app ID.")
    val projectNumber = projectInfo["project_number"] as? String ?: error("Missing Firebase project number.")
    val projectId = projectInfo["project_id"] as? String ?: error("Missing Firebase project ID.")
    val apiKey = (client["api_key"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.get("current_key") as? String }
        ?.firstOrNull() ?: error("Missing Firebase QA API key.")
    // Only the selected QA client and non-service-account client configuration.
    require(projectNumber.matches(Regex("[0-9]+")) && appId.matches(Regex("1:$projectNumber:android:[a-fA-F0-9]+")) &&
        projectId.matches(Regex("[a-z0-9-]+")) && apiKey.matches(Regex("[A-Za-z0-9_-]+"))) {
        "Invalid Firebase QA client configuration."
    }
    mapOf("google_app_id" to appId, "google_api_key" to apiKey, "gcm_defaultSenderId" to projectNumber, "project_id" to projectId)
} else null

android {
    namespace = "app.msx"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "app.arx.vpn"
        minSdk = 24
        targetSdk = 36
        versionCode = (project.property("msx.versionCode") as String).toInt()
        versionName = project.property("msx.versionName") as String

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("full") { dimension = "distribution" }
        create("play") { dimension = "distribution" }
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasReleaseKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        if (analyticsQaResources != null) {
            create("analyticsQa") {
                initWith(getByName("release"))
                applicationIdSuffix = ".analyticsqa"
                matchingFallbacks += listOf("release")
                // QA has its own package and test signature, never the owner's release key.
                signingConfig = signingConfigs.getByName("debug")
                isDebuggable = false
                // Retain generated Firebase resource names for SDK string-resource lookup.
                isMinifyEnabled = false
                isShrinkResources = false
                analyticsQaResources.forEach { (name, value) -> resValue("string", name, value) }
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        if (analyticsQaResources != null) resValues = true
    }

    sourceSets.getByName("debug").kotlin.srcDir("src/noAnalyticsQa/kotlin")
    sourceSets.getByName("release").kotlin.srcDir("src/noAnalyticsQa/kotlin")
    sourceSets.getByName("main").assets.directories.add(
        rootProject.file("shared/build/composeResForAndroid").path,
    )
    sourceSets.getByName("main").assets.directories.add(file("geo").path)

    val buildingBundle = gradle.startParameter.taskNames.any { it.contains("bundle", ignoreCase = true) }
    splits {
        abi {
            isEnable = !buildingBundle
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            isUniversalApk = false
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols += "**/*.so"
        }
    }
}

if (analyticsQaResources != null) {
    androidComponents {
        beforeVariants(selector().withBuildType("analyticsQa")) { variant ->
            // No QA variant derived from the Play distribution.
            if (variant.productFlavors.any { it.first == "distribution" && it.second == "play" }) variant.enable = false
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

configurations.configureEach {
    resolutionStrategy {
        force(
            "org.jetbrains.kotlin:kotlin-stdlib:${libs.versions.kotlin.get()}",
            "org.jetbrains.kotlin:kotlin-stdlib-jdk7:${libs.versions.kotlin.get()}",
            "org.jetbrains.kotlin:kotlin-stdlib-jdk8:${libs.versions.kotlin.get()}",
        )
    }
}

tasks.matching {
    it.name.matches(Regex("merge.*Assets")) || it.name.contains("lint", ignoreCase = true)
}.configureEach {
    dependsOn(":shared:copyComposeResForAndroid")
}

dependencies {
    if (analyticsQaResources != null) {
        add("analyticsQaImplementation", "com.google.firebase:firebase-analytics:24.0.0")
    }
    implementation(project(":shared"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.coil.compose)
    implementation(libs.coil.svg)

    implementation(libs.zxing.core)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.bouncycastle)

    implementation(files("libs/msxcore.aar"))

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
}
