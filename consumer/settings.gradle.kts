pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        // A release on Maven Central must not stand in for the library that was just built
        exclusiveContent {
            forRepository { maven(uri("../moneyer/build/repository")) }
            filter { includeGroup("pl.mbaracz") }
        }
        mavenCentral()
    }
    versionCatalogs { create("libs") { from(files("../gradle/libs.versions.toml")) } }
}

rootProject.name = "moneyer-consumer"

include(":with-serialization", ":without-serialization")
