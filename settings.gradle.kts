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
include(":app")
include(":core:designsystem", ":core:git", ":core:settings", ":core:workspace")
include(":feature:editor", ":feature:explorer", ":feature:home", ":feature:scm", ":feature:settings")

// Vendored and modified Sora Editor core.
include(":sora-editor")
project(":sora-editor").projectDir = file("third_party/sora-editor")
