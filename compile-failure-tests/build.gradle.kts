plugins { alias(libs.plugins.kotlin.jvm) }

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
        freeCompilerArgs.add("-Xreturn-value-checker=full")
    }
}

dependencies {
    testImplementation(project(":moneyer"))
    testImplementation(kotlin("test"))
    testImplementation(libs.kotlin.compiler.embeddable)
}
