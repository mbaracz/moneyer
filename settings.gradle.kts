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

include(":moneyer", ":benchmarks", ":compile-failure-tests", ":iso-currency-generator")
