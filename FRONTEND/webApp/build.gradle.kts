import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "webApp.js"

                @Suppress("DEPRECATION")
                devServer = (devServer ?: KotlinWebpackConfig.DevServer()).apply {
                    port = 8081
                    static = mutableListOf(project.rootDir.path, project.projectDir.path)
                }
            }
        }

        binaries.executable()
    }

    tasks.withType<org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenExec>().configureEach {
        binaryenArguments.set(
            listOf(
                "--enable-gc",
                "--enable-reference-types",
                "--enable-exception-handling",
                "--enable-bulk-memory",
                "--enable-nontrapping-float-to-int",
                "--no-inline=kotlin.wasm.internal.throwValue",
                "--no-inline=kotlin.wasm.internal.getKotlinException",
                "--no-inline=kotlin.wasm.internal.jsToKotlinStringAdapter",
                "-O2"
            )
        )
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.components.resources)
            implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
        }

        wasmJsMain.dependencies {
            implementation(libs.compose.ui)
        }
    }
}