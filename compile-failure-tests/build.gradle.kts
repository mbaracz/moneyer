@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.ReturnValueCheckerMode

plugins { alias(libs.plugins.kotlin.jvm) }

kotlin {
    returnValueCheckerMode = ReturnValueCheckerMode.Full
    returnValueCheckerModeForTests = ReturnValueCheckerMode.Full

    compilerOptions { allWarningsAsErrors = true }
}

dependencies {
    testImplementation(project(":moneyer"))
    testImplementation(kotlin("test"))
    testImplementation(libs.kotlin.compiler.embeddable)

    // For the examples in the documentation
    testRuntimeOnly(libs.h2)
    testRuntimeOnly(libs.kotlin.serialization.plugin)
    testRuntimeOnly(libs.kotlinx.serialization.json)
}

// Undeclared, a change to the documentation would leave the tests up to date
tasks.test {
    inputs.file("../README.md")
    inputs.dir("../docs")
    systemProperty("moneyer.dependency", libs.moneyer.get().toString())
}
