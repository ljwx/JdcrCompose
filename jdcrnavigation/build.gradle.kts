plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.serialization)
    `maven-publish`
}

kotlin {
    sourceSets.named("jvmMain") { kotlin.srcDir("src/nonAndroidMain/kotlin") }
    sourceSets.iosMain { kotlin.srcDir("src/nonAndroidMain/kotlin") }
    sourceSets.webMain { kotlin.srcDir("src/nonAndroidMain/kotlin") }

    sourceSets.commonMain.dependencies {
        api(libs.compose.foundation)
        api(libs.androidx.navigation3.runtime)
        api(libs.compose.navigation3)
        api(libs.kotlinx.serialization.core)
        api(libs.kotlinx.coroutines.core)
        implementation(libs.androidx.lifecycle.runtimeCompose)
        implementation(libs.androidx.lifecycle.viewmodelCompose)
    }
    sourceSets.commonTest.dependencies { implementation(libs.kotlinx.coroutines.test) }
    sourceSets.androidMain.dependencies {
        implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    }
}
