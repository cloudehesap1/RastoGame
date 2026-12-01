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

rootProject.name = "Rasto"

include(":app")
include(":core:model")
include(":core:designsystem")
include(":networking")
include(":authentication")
include(":profile")
include(":game-engine")
include(":games")
