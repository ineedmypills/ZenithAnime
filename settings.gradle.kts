pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven { url = uri("https://repo1.maven.org/maven2/") }
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { url = uri("https://repo1.maven.org/maven2/") }
        maven {
            url = uri("https://dl.frostwire.com/maven")
            content {
                includeGroup("com.frostwire")
            }
        }
    }
}

rootProject.name = "Zenith"
include(":app")
include(":core:di")
include(":core:provider-contract")
include(":core:domain")
include(":core:data")
include(":core:ui")
include(":feature:onboarding")
include(":feature:home")
include(":feature:bookmarks")
include(":feature:search")
include(":feature:details")
include(":feature:settings")
include(":feature:player")
include(":navigation")
include(":desktopApp")
