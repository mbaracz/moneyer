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
}
