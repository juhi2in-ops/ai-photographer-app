pluginManagement {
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
        mavenCentral()
        // Needed later for c2pa-android (Captured Real), see docs/RESOURCES.md
        maven("https://jitpack.io")
    }
}

rootProject.name = "RealPhotoStudio"

// Pure-Kotlin logic (scene presets, exposure tuning, device tiers).
// It has no Android dependency, so its tests run anywhere: ./gradlew -p core-logic test
includeBuild("core-logic")

include(":app")
