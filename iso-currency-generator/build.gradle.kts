plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
        freeCompilerArgs.add("-Xreturn-value-checker=full")
    }
}

// `./gradlew :iso-currency-generator:run` rewrites the generated files
application { mainClass = "pl.mbaracz.moneyer.generator.MainKt" }

dependencies { testImplementation(kotlin("test")) }

// The tests read these files from disk.
// Undeclared, a change to one would leave the tests up to date
tasks.test {
    inputs.dir("data")
    inputs.file("../moneyer/src/commonMain/kotlin/pl/mbaracz/moneyer/IsoCurrencies.kt")
    inputs.file("../docs/iso-currencies.md")
}
