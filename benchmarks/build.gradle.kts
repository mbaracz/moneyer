@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.ReturnValueCheckerMode

plugins {
    alias(libs.plugins.kotlin.allopen)
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlinx.benchmark)
}

kotlin {
    returnValueCheckerMode = ReturnValueCheckerMode.Full
    returnValueCheckerModeForTests = ReturnValueCheckerMode.Full

    compilerOptions { allWarningsAsErrors = true }
}

// JMH extends the state classes
allOpen { annotation("org.openjdk.jmh.annotations.State") }

dependencies {
    implementation(project(":moneyer"))
    implementation(libs.joda.money)
    implementation(libs.kotlinx.benchmark.runtime)
    implementation(libs.moneta.core)
    testImplementation(kotlin("test"))
}

benchmark {
    targets { register("main") }
    configurations.named("main") {
        warmups = 5
        iterations = 5
        iterationTime = 1
        iterationTimeUnit = "s"
        mode = "avgt"
        outputTimeUnit = "ns"
        advanced("jvmForks", 2)
    }
}
