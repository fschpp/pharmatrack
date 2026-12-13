pluginManagement {
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2/") // espejo de Maven Central: central devuelve 429 a los runners de GitHub
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2/") // espejo de Maven Central: central devuelve 429 a los runners de GitHub
        google()
        mavenCentral()
    }
}

rootProject.name = "farmacia"
include(":core", ":app")
