@file:OptIn(ExperimentalAbiValidation::class, ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.ReturnValueCheckerMode
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.dokka)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    `maven-publish`
}

group = "pl.mbaracz"

version = libs.versions.moneyer.get()

publishing {
    repositories {
        maven {
            name = "build"
            url = uri(layout.buildDirectory.dir("repository"))
        }
    }
}

kotlin {
    explicitApi()

    abiValidation()

    returnValueCheckerMode = ReturnValueCheckerMode.Full
    returnValueCheckerModeForTests = ReturnValueCheckerMode.Full

    compilerOptions { allWarningsAsErrors = true }

    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_1_8
            // Without this, a call to a JDK API newer than 8 would compile and fail on Java 8
            freeCompilerArgs.add("-Xjdk-release=1.8")
        }
    }
    js {
        nodejs {
            // The slowest property test can take longer than the default 2s
            testTask { useMocha { timeout = "60s" } }
        }
    }
    wasmJs { nodejs() }

    linuxX64()
    linuxArm64()
    mingwX64()
    macosArm64()
    iosArm64()
    iosSimulatorArm64()
    iosX64()
    tvosArm64()
    tvosSimulatorArm64()
    watchosArm64()
    watchosDeviceArm64()
    watchosSimulatorArm64()

    sourceSets {
        // Optional at runtime on the JVM.
        // A klib needs its dependencies to link, so the other targets use `api`
        commonMain.dependencies { compileOnly(libs.kotlinx.serialization.core) }
        webMain.dependencies { api(libs.kotlinx.serialization.core) }
        nativeMain.dependencies { api(libs.kotlinx.serialization.core) }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.serialization.json)
        }
    }
}

dokka {
    dokkaPublications.configureEach { failOnWarning = true }
    dokkaSourceSets.configureEach { reportUndocumented = true }

    // Dokka refuses a samples directory that two source sets share
    dokkaSourceSets.commonMain { samples.from("src/commonTest/kotlin") }
    dokkaSourceSets.named("jvmMain") { samples.from("src/jvmTest/kotlin") }
}

// Without this, `check` skips targets that have no test task, such as iosArm64
tasks.check {
    dependsOn(kotlin.targets.map { target -> target.compilations.map { it.compileTaskProvider } })
    dependsOn(tasks.dokkaGenerate)
}
