import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins { alias(libs.plugins.kotlin.multiplatform) }

kotlin {
    explicitApi()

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

    sourceSets { commonTest.dependencies { implementation(kotlin("test")) } }
}

// Without this, `check` skips targets that have no test task, such as iosArm64
tasks.check {
    dependsOn(kotlin.targets.map { target -> target.compilations.map { it.compileTaskProvider } })
}
