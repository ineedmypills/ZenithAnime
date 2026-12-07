import dev.nucleusframework.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm")
    alias(libs.plugins.spotless)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.nucleus)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

nucleus.application {
    mainClass = "com.pilldev.zenith.desktop.MainKt"
    buildTypes.release.proguard {
        isEnabled.set(false)
    }
    nativeDistributions {
        targetFormats(
            TargetFormat.Dmg,
            TargetFormat.Msi,
            TargetFormat.Nsis,
            TargetFormat.Deb,
            TargetFormat.AppImage,
            TargetFormat.Flatpak,
        )
        packageName = "Zenith"
        packageVersion = "0.1.0"
        description = "Zenith Anime Media Player"
        vendor = "ZenithAnimeORG"
        copyright = "Copyright (c) 2026 ZenithAnimeORG"
        homepage = "https://github.com/ineedmypills/ZenithAnime"
        modules("java.sql", "java.naming", "java.management", "jdk.unsupported")
        protocol("Zenith", "zenith")
        linux {
            packageVersion = "0.1.0"
            debMaintainer = "maintainers@zenithanime.org"
            menuGroup = "AudioVideo"
            appCategory = "AudioVideo"
            shortcut = true
        }
        windows {
            packageVersion = "0.1.0"
            menuGroup = "Zenith"
            shortcut = true
            dirChooser = true
            upgradeUuid = "8f4e2c1a-7b3d-4e9f-a6c2-1d5b8e3f9a20"
        }
        macOS {
            // macOS jpackage rejects major version 0 in CFBundleVersion / --app-version
            packageVersion = "1.0.0"
            bundleID = "com.pilldev.zenith"
            signing {
                sign.set(providers.environmentVariable("MACOS_SIGN").map { it.toBoolean() }.orElse(false))
                identity.set(providers.environmentVariable("MACOS_SIGNING_IDENTITY"))
                keychain.set(providers.environmentVariable("MACOS_KEYCHAIN_PATH"))
            }
            notarization {
                appleID.set(providers.environmentVariable("APPLE_ID"))
                password.set(providers.environmentVariable("APPLE_APP_PASSWORD"))
                teamID.set(providers.environmentVariable("APPLE_TEAM_ID"))
            }
        }
    }
}

dependencies {
    implementation(project(":navigation"))
    implementation(project(":core:domain"))
    implementation(project(":core:di"))
    implementation(project(":core:data"))
    implementation(project(":core:ui"))
    implementation(project(":core:provider-contract"))
    implementation(libs.kotlin.inject.runtime)
    ksp(libs.kotlin.inject.compiler)
    implementation(project(":feature:home"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:search"))
    implementation(project(":feature:bookmarks"))
    implementation(project(":feature:details"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:player"))
    implementation(compose.desktop.currentOs)
    implementation(libs.compose.material3)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kermit)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.sqlite.bundled)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.client.encoding)
    implementation(libs.ktor.serialization.json)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.ktor3)
    implementation(libs.haze)
    implementation(libs.haze.blur)
    implementation(libs.decompose)
    implementation(libs.decompose.compose)
    implementation(libs.decompose.compose.experimental)
    implementation(libs.mvikotlin)
    implementation(libs.mvikotlin.main)
    implementation(libs.mvikotlin.extensions.coroutines)
    implementation(libs.nucleus.core.runtime)
    implementation(libs.nucleus.updater.runtime)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.compose.ui.test.junit4)
}

tasks.withType<Test>().configureEach {
    forkEvery = 1
}
