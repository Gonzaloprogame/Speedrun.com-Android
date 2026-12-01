pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Google-hosted mirror of Maven Central, used first to avoid Maven Central throttling (HTTP 429).
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
}

rootProject.name = "SpeedrunMobile"

include(":app")

include(":core:common")
include(":core:model")
include(":core:domain")
include(":core:network")
include(":core:database")
include(":core:datastore")
include(":core:data")
include(":core:designsystem")
include(":core:ui")
include(":core:navigation")
include(":core:testing")

include(":feature:home")
include(":feature:games")
include(":feature:categories")
include(":feature:leaderboards")
include(":feature:runs")
include(":feature:runners")
include(":feature:profile")
include(":feature:timer")
include(":feature:splits")
include(":feature:statistics")
include(":feature:favorites")
include(":feature:competitions")
include(":feature:notifications")
include(":feature:settings")
include(":feature:onboarding")
include(":feature:moderation")

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
