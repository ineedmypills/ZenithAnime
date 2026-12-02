plugins {
    id("zenith.multiplatform.library")
    alias(libs.plugins.spotless)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

kotlin {
    explicitApi = null

    sourceSets {
        commonMain {
            dependencies {
                api(project(":core:domain"))
                api(project(":core:di"))
                api(project(":core:ui"))
                api(project(":feature:onboarding"))
                api(project(":feature:home"))
                api(project(":feature:bookmarks"))
                api(project(":feature:search"))
                api(project(":feature:details"))
                api(project(":feature:settings"))
                api(project(":feature:player"))

                api(libs.decompose)
                api(libs.decompose.compose)
                api(libs.decompose.compose.experimental)
                api(libs.mvikotlin)
                api(libs.mvikotlin.main)
                api(libs.mvikotlin.extensions.coroutines)

                implementation(libs.compose.material3)
                implementation(libs.compose.material.icons.extended)
                implementation(libs.kotlinx.collections.immutable)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kermit)
                implementation(libs.haze)
                implementation(libs.haze.blur)
                implementation(libs.haze.blur.material3)
                implementation(libs.coil.compose)
                implementation(libs.kotlin.inject.runtime)
            }
        }
        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

dependencies {
    add("kspCommonMainMetadata", libs.kotlin.inject.compiler)
    add("kspAndroid", libs.kotlin.inject.compiler)
    add("kspJvm", libs.kotlin.inject.compiler)
}
