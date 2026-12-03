import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":feature:floor-shell"))

    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(libs.compose.material3)
    implementation(libs.kotlinx.coroutinesSwing)
    implementation(libs.compose.uiToolingPreview)
    implementation(libs.koin.compose)
    implementation(libs.ktor.client.cio)
}

compose.desktop {
    application {
        mainClass = "com.tecnotactil.smartwms.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.tecnotactil.smartwms"
            packageVersion = "1.0.0"
        }
    }
}
