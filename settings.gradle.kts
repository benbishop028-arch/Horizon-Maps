pluginManagement {
    // (Google's official copy of Maven Central first: Maven Central often refuses GitHub's build machines with "too many requests")
    repositories { google(); maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }; mavenCentral(); gradlePluginPortal() }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // (Google's official copy of Maven Central, tried first; see pluginManagement above)
        maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
        mavenCentral()
    }
}
rootProject.name = "HorizonNav"
include(":app")
