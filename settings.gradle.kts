pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()

        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    // Compose for iPhone is compiled with Kotlin 2.3, which 2.2 cannot read. Android and desktop keep the version of the catalog.
    if (providers.gradleProperty("appleOnly").isPresent) versionCatalogs { create("libs") { version("kotlin", "2.3.21") } }
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()

        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
    }
}

rootProject.name = "ARX VPN"
if (providers.gradleProperty("appleOnly").isPresent) {
    include(":shared")
    project(":shared").buildFileName = "apple.gradle.kts"
} else {
include(":app")
project(":app").projectDir = file("android")
include(":shared")
include(":desktop")
}
