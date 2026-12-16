plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    `maven-publish`
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.compose.foundation)
        implementation(libs.compose.material3)
    }
    sourceSets.jvmTest.dependencies {
        implementation(compose.desktop.currentOs)
    }
}
