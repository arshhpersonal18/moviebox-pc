pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MovieboxPC"

include(":core:model")
include(":core:network")
include(":core:database")
include(":core:playback")
include(":core:designsystem")
include(":data")
include(":composeApp")
