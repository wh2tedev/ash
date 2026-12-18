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
        mavenCentral()
        maven("https://jitpack.io") { content { includeGroupByRegex("com\\.github\\.termux.*") } }
    }
}

rootProject.name = "lumen"
include(":app")
include(":core:designsystem", ":core:settings", ":core:workspace")
include(":feature:editor", ":feature:explorer", ":feature:home", ":feature:settings")

// Vendored and modified Sora Editor core.
include(":sora-editor")
project(":sora-editor").projectDir = file("third_party/sora-editor")
