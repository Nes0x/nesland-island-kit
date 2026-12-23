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
rootProject.name = "nesland-island-kit"
include(":island-sdk")
include(":island-sdk-compose")
include(":island-cards-core")
include(":island-cards-ui")
include(":island-tasker-plugin")
