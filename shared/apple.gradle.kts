plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    compilerOptions { freeCompilerArgs.add("-Xskip-metadata-version-check") }
    iosArm64()
    iosSimulatorArm64()
    applyDefaultHierarchyTemplate()
    targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "ArxUI"
            isStatic = true
        }
    }
    sourceSets {
        commonMain {
            kotlin.setSrcDirs(listOf("src/iosCommonMain/kotlin"))
            dependencies {
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:${libs.versions.coroutines.get()}")
                implementation(libs.compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.ui)
                implementation(libs.compose.material3.mp)
            }
        }
        commonTest {
            // the shared tests cover code the iPhone app does not contain; its own tests are in iosTest
            kotlin.setSrcDirs(emptyList<String>())
            dependencies { implementation(kotlin("test")) }
        }
    }
}
