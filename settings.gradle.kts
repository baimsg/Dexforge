rootProject.name = "dexforge"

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
    }

    includeBuild("./build-logic")
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("com.android.settings") version "9.3.1"
}


android {
    compileSdk {
        version = release(37)
    }
    targetSdk {
        version = release(37)
    }
    minSdk {
        version = release(24)
    }
}


dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven(url = "https://jitpack.io")
        mavenLocal()
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":thirdparty:arsc-lib")
include(":thirdparty:mutator")
include(":thirdparty:sonner")

include(":platform:system")
include(":platform:hidden-api")

include(":data:models")
include(":data:database")
include(":data:datastore")
include(":data:core")
include(":data:domain")

include(":framework:common")
include(":framework:routing")
include(":framework:imageloading")
include(":framework:designsystem")
include(":framework:apk")
include(":framework:mcp")

include(":feature:home")
include(":feature:dashboard")
include(":feature:apps")
include(":feature:tasks")
include(":feature:settings")
include(":feature:tutorial")

include(":app:dexforge")
