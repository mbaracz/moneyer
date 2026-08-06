plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin { compilerOptions { allWarningsAsErrors = true } }

application { mainClass = "MainKt" }

dependencies { implementation(libs.moneyer) }

tasks.check { dependsOn(tasks.run) }
