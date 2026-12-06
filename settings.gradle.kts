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
    }
}

rootProject.name = "advance-linux"

include(":app")
// Modules to be added in future milestones:
// include(":core")
// include(":design")
// include(":database")
// include(":permissions")
// include(":monitoring")
// include(":device-intelligence")
// include(":game-detection")
// include(":optimization")
// include(":shizuku")
// include(":overlay")
// include(":dashboard")
// include(":feature")
