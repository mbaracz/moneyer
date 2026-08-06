plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    compilerOptions { allWarningsAsErrors = true }

    jvm()
    js { nodejs() }
    wasmJs { nodejs() }
    linuxX64()

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.moneyer)
        }
    }
}
