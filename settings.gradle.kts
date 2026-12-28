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
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "VGAiStudio"

include(":app")

// Core infrastructure modules
include(":core:designsystem")
include(":core:database")
include(":core:network")
include(":core:security")

// Feature modules
include(":feature:chat")
include(":feature:actions")
include(":feature:terminal")
include(":feature:files_git")
include(":feature:models")
include(":feature:settings")
