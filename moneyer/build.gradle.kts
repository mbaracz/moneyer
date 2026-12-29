@file:OptIn(ExperimentalAbiValidation::class, ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.HasConfigurableKotlinCompilerOptions
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.ReturnValueCheckerMode
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    alias(libs.plugins.dokka)
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.maven.publish)
    signing
}

group = "pl.mbaracz"

version = libs.versions.moneyer.get()

val repositoryUrl = "https://github.com/mbaracz/moneyer"

mavenPublishing {
    publishToMavenCentral()

    pom {
        name = "moneyer"
        description = "Type-safe money library for Kotlin Multiplatform"
        url = repositoryUrl
        licenses {
            license {
                name = "Apache-2.0"
                url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
            }
        }
        developers {
            developer {
                id = "mbaracz"
                name = "mbaracz"
            }
        }
        scm {
            url = repositoryUrl
            connection = "scm:git:$repositoryUrl.git"
            developerConnection = "scm:git:$repositoryUrl.git"
        }
    }
}

signing { useGpgCmd() }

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

    targets.configureEach {
        val isKlib =
            platformType != KotlinPlatformType.common && platformType != KotlinPlatformType.jvm
        if (isKlib && this is HasConfigurableKotlinCompilerOptions<*>) {
            compilerOptions.freeCompilerArgs.add("-Xklib-relative-path-base=$projectDir")
        }
    }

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

val checkPublications =
    tasks.register("checkPublications") {
        dependsOn("publishAllPublicationsToBuildRepository")

        val version = libs.versions.moneyer.get()
        val repository = layout.buildDirectory.dir("repository/pl/mbaracz").get().asFile
        val targets = kotlin.targets.size
        val artifacts = provider {
            publishing.publications.withType<MavenPublication>().map { it.artifactId }
        }

        doLast {
            check(artifacts.get().size == targets) {
                "Expected $targets publications, found ${artifacts.get()}"
            }

            val files = listOf("-sources.jar", "-javadoc.jar", ".module", ".pom")
            val elements = listOf("name", "description", "url", "licenses", "developers", "scm")

            for (artifact in artifacts.get()) {
                val path = "$artifact/$version/$artifact-$version"
                val main = listOf(".jar", ".klib").filter { repository.resolve(path + it).isFile }
                val missing = files.filterNot { repository.resolve(path + it).isFile }
                check(main.isNotEmpty() && missing.isEmpty()) {
                    "$artifact has the main files $main and lacks $missing"
                }

                val pom = repository.resolve("$path.pom").readText()
                val absent = elements.filterNot { "\n  <$it>" in pom }
                check(absent.isEmpty()) { "The POM of $artifact lacks $absent" }
            }
        }
    }

// Without this, `check` skips targets that have no test task, such as iosArm64
tasks.check {
    dependsOn(kotlin.targets.map { target -> target.compilations.map { it.compileTaskProvider } })
    dependsOn(tasks.dokkaGenerate)
    dependsOn(checkPublications)
}
