import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":app:shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)

    testImplementation(libs.kotlin.test)
}

// Developer tool, not part of the app: opens the component gallery (Story 1.14).
// The packaged app keeps `hu.toliver.matutine.MainKt` as its main class below.
tasks.register<JavaExec>("runGallery") {
    group = "application"
    description = "Opens the component gallery window (developer tool)."
    mainClass.set("hu.toliver.matutine.GalleryMainKt")
    classpath = sourceSets["main"].runtimeClasspath
}

compose.desktop {
    application {
        mainClass = "hu.toliver.matutine.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "hu.toliver.matutine"
            packageVersion = "1.0.0"
        }
    }
}