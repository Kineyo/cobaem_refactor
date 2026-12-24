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

rootProject.name = "cobaem-refactor"
include(":app")
include(":core-designsystem")
include(":core-data")
include(":core-native")
include(":feature-home")
include(":feature-academic")
include(":feature-games")
include(":feature-about")
