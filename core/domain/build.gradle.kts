plugins {
    id("zenith.kmp.domain")
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    explicitApi = null

    sourceSets {
        commonMain {
            dependencies {
                api(project(path = ":core:provider-contract"))
                api(libs.kotlinx.collections.immutable)
                implementation(libs.kotlin.inject.runtime)
                api(libs.kermit)
                api(libs.arrow.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.coroutines.core)
            }
        }
        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.turbine)
            }
        }
    }
}

dependencies {
    add("kspCommonMainMetadata", libs.kotlin.inject.compiler)
    add("kspJvm", libs.kotlin.inject.compiler)
}
