plugins {
    id("zenith.multiplatform.library")
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    explicitApi = null

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:domain"))
            implementation(project(":core:di"))

            implementation(libs.kotlin.inject.runtime)
            implementation(libs.kermit)
            implementation(libs.kotlinx.collections.immutable)

            api(libs.decompose)
            api(libs.mvikotlin)
            api(libs.mvikotlin.main)
            api(libs.mvikotlin.extensions.coroutines)

            // Compose Multiplatform
            api(libs.compose.components.resources)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            api(libs.compose.material3)
            api(libs.compose.material3.window.size)
            api(libs.compose.material.icons.extended)
            implementation(libs.compose.ui)
            api("org.jetbrains.compose.ui:ui-tooling-preview:${libs.versions.composeMultiplatform.get()}")

            // Image loading & Effects
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.coil.svg)
            api(libs.haze)
            api(libs.haze.blur)
            api(libs.haze.blur.material3)
            implementation(libs.material.kolor)
            implementation(libs.kmpalette.core)
            implementation(libs.reorderable)
            api(libs.skeletal)
            implementation(libs.cache4k)
        }

        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.androidx.compose.ui.tooling.preview)
            implementation(libs.androidx.activity.compose)
        }

        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.junit)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.mvikotlin.main)
            implementation(libs.turbine)
        }
    }
}

dependencies {
    add("kspCommonMainMetadata", libs.kotlin.inject.compiler)
    add("kspAndroid", libs.kotlin.inject.compiler)
    add("kspJvm", libs.kotlin.inject.compiler)
}

compose.resources {
    publicResClass = true
}
