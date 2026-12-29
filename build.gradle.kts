plugins {
    alias(libs.plugins.dokka) apply false
    alias(libs.plugins.kotlin.allopen) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlinx.benchmark) apply false
    alias(libs.plugins.maven.publish) apply false
    alias(libs.plugins.spotless)
}

spotless {
    kotlin {
        target("*/src/**/*.kt", "consumer/*/src/**/*.kt")
        ktfmt(libs.versions.ktfmt.get()).kotlinlangStyle()
    }
    kotlinGradle {
        target("*.gradle.kts", "*/*.gradle.kts", "consumer/*/*.gradle.kts")
        ktfmt(libs.versions.ktfmt.get()).kotlinlangStyle()
    }
}

// An included build would use the project in place of the published artifact
val checkConsumer =
    tasks.register<GradleBuild>("checkConsumer") {
        dependsOn(":moneyer:publishAllPublicationsToBuildRepository")
        dir = file("consumer")
        tasks = listOf("check")
    }

tasks.check { dependsOn(checkConsumer) }
