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
    }
}

rootProject.name = "lumen"
include(":app", ":core:designsystem", ":core:workspace", ":feature:editor", ":feature:explorer")

// Vendored and modified Sora Editor core.
include(":sora-editor")
project(":sora-editor").projectDir = file("third_party/sora-editor")
