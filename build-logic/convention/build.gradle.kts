plugins {
    `kotlin-dsl`
}

group = "com.pilldev.zenith.buildlogic"

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
}

gradlePlugin {
    plugins {
    }
}
