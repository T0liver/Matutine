import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// The token gate loads the same TTF files as Compose. The fonts stay in app/shared, and the build
// copies the four the gate draws into fonts/ of the web bundle, next to index.html.
val copyGateFonts by tasks.registering(Sync::class) {
    from(project(":app:shared").layout.projectDirectory.dir("src/commonMain/composeResources/font")) {
        include(
            "newsreader_semibold.ttf",
            "schibsted_grotesk_regular.ttf",
            "schibsted_grotesk_medium.ttf",
            "schibsted_grotesk_semibold.ttf",
        )
    }
    into(layout.buildDirectory.dir("generated/gateFonts/fonts"))
}

kotlin {
    js {
        browser()
        binaries.executable()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":app:shared"))

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
        }
        // The bundle's root is the resources root, so generated/gateFonts/fonts becomes fonts/.
        // webMain comes from the default hierarchy template, so it appears after this block runs.
        configureEach {
            if (name == "webMain") {
                resources.srcDir(files(layout.buildDirectory.dir("generated/gateFonts")).builtBy(copyGateFonts))
            }
        }
    }
}
