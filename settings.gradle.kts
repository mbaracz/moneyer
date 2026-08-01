pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "moneyer-root"

include(":moneyer", ":compile-failure-tests", ":iso-currency-generator")
