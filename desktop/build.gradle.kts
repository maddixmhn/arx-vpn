import org.jetbrains.compose.desktop.application.dsl.TargetFormat

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17

        freeCompilerArgs.add("-Xskip-metadata-version-check")
    }
}

val msxVersion = project.property("msx.versionName") as String

val generateVersion = tasks.register("generateVersion") {
    val out = layout.buildDirectory.dir("generated/version")
    val version = msxVersion
    inputs.property("version", version)
    outputs.dir(out)
    doLast {
        val dir = out.get().asFile.resolve("app/msx/desktop")
        dir.mkdirs()
        dir.resolve("BuildVersion.kt").writeText(
            "package app.msx.desktop\n\ninternal const val BUILD_VERSION = \"$version\"\n",
        )
    }
}

kotlin.sourceSets.main {
    kotlin.srcDir(generateVersion)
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

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStandardStreams = System.getenv("ARX_LIVE_TUN") == "1"
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(libs.compose.material3.mp)
    implementation(libs.compose.components.resources)
    implementation(libs.lifecycle.viewmodel.compose.mp)
    implementation(libs.lifecycle.runtime.compose.mp)
    implementation(libs.coil.compose)
    implementation(libs.coil.svg)
    implementation(libs.compose.native.tray)
    implementation(libs.jna)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.compose.ui:ui-test:${libs.versions.composeMultiplatform.get()}")
    testImplementation("org.junit.platform:junit-platform-launcher")
}

compose.desktop {
    application {
        mainClass = "app.msx.desktop.GuiKt"
        jvmArgs += listOf(
            "-XX:TieredStopAtLevel=1",
            "-Xms48m",
            "-Xmx768m",
            "-XX:+UseSerialGC",
            "-XX:MinHeapFreeRatio=10",
            "-XX:MaxHeapFreeRatio=25",
        )
        if (System.getProperty("os.name").startsWith("Linux")) {
            jvmArgs += listOf("--add-opens=java.desktop/sun.awt.X11=ALL-UNNAMED")
        }
        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Rpm, TargetFormat.AppImage, TargetFormat.Msi, TargetFormat.Dmg)
            modules("java.net.http", "jdk.localedata")
            packageName = "ARX VPN"
            // Installers want three numbers, macOS wants the first above zero, and Windows only replaces a lower one than the
            // installed 1.2.1. People see msx.versionName everywhere else.
            packageVersion = "1.3." + project.property("msx.versionCode")
            description = "ARX VPN client"
            vendor = "ARX VPN Studio"
            linux {
                iconFile.set(project.file("icons/arx-vpn.png"))
                packageName = "arx-vpn"
                menuGroup = "Network"
                shortcut = true
            }
            windows {
                iconFile.set(project.file("icons/arx-vpn.ico"))
                menuGroup = "ARX VPN"
                shortcut = true
            }
            macOS {
                iconFile.set(project.file("icons/arx-vpn.icns"))
                bundleID = "app.msx"
                minimumSystemVersion = "12.0"
            }
        }
    }
}
