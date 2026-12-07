import java.io.StringReader
import java.util.Properties
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.tasks.Jar

plugins {
    id("zenith.multiplatform.library")
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.androidx.room)
}

abstract class GenerateSecretsTask : DefaultTask() {
    @get:Input
    abstract val secrets: MapProperty<String, String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val values = secrets.get()
        val outFile = outputDir.get().asFile.resolve("com/pilldev/zenith/data/BuildSecrets.kt")
        outFile.parentFile.mkdirs()

        fun escapeKotlin(raw: String): String =
            raw
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("$", "\\$")
                .replace("\n", "\\n")
                .replace("\r", "\\r")

        outFile.writeText(
            buildString {
                appendLine("package com.pilldev.zenith.data")
                appendLine()
                appendLine("internal object BuildSecrets {")
                for ((key, value) in values.toSortedMap()) {
                    appendLine("    const val $key: String = \"${escapeKotlin(value)}\"")
                }
                appendLine("}")
            },
        )
    }
}

val localPropsProvider =
    providers
        .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
        .asText
        .map { content ->
            Properties().apply { load(StringReader(content)) }
        }.orElse(Properties())

fun resolveSecret(name: String): Provider<String> =
    providers
        .environmentVariable(name)
        .orElse(providers.gradleProperty(name))
        .orElse(localPropsProvider.map { it.getProperty(name) ?: "" })
        .orElse("")

val generateSecrets =
    tasks.register<GenerateSecretsTask>("generateSecrets") {
        outputDir.set(layout.buildDirectory.dir("generated/secrets/kotlin"))
        secrets.put("GOOGLE_DRIVE_DESKTOP_CLIENT_ID", resolveSecret("GOOGLE_DRIVE_DESKTOP_CLIENT_ID"))
        secrets.put("GOOGLE_DRIVE_WEB_CLIENT_ID", resolveSecret("GOOGLE_DRIVE_WEB_CLIENT_ID"))
        secrets.put("GOOGLE_DRIVE_ANDROID_CLIENT_ID", resolveSecret("GOOGLE_DRIVE_ANDROID_CLIENT_ID"))
        secrets.put("GOOGLE_DRIVE_DESKTOP_CLIENT_SECRET", resolveSecret("GOOGLE_DRIVE_DESKTOP_CLIENT_SECRET"))
    }

room {
    schemaDirectory("$projectDir/schemas")
}

kotlin {
    explicitApi = null

    sourceSets {
        commonMain {
            kotlin.srcDir(generateSecrets.flatMap { it.outputDir })
            dependencies {
                implementation(project(path = ":core:provider-contract"))
                implementation(project(path = ":core:domain"))
                implementation(project(path = ":core:di"))
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlin.inject.runtime)
                implementation(libs.arrow.resilience)

                // Cache & I/O
                implementation(libs.cache4k)
                implementation(libs.okio)
                implementation(libs.kotlinx.io.core)
                api(libs.androidx.datastore.core.okio)

                // Ktor
                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.okhttp)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.serialization.json)
                implementation(libs.ktor.client.logging)
                implementation(libs.ktor.client.auth)
                implementation(libs.ktor.client.encoding)
                implementation(libs.ktor.client.websockets)
                implementation(libs.ktor.server.core)
                implementation(libs.ktor.server.cio)
                implementation(libs.ktor.server.partial.content)
                implementation(libs.ktor.server.auto.head.response)

                // Room KMP & SQLite
                implementation(libs.androidx.room.runtime)
                implementation(libs.androidx.room.paging)
                implementation(libs.androidx.sqlite.bundled)
                implementation(libs.androidx.paging.common)

                // Torrent
                implementation(libs.jlibtorrent)

                // Scraper
                implementation(libs.quickjs.kt)
                implementation(libs.quickjs.kt.converter.ktxserialization)
            }
        }

        androidMain {
            dependencies {
                implementation(libs.androidx.core.ktx)
                implementation(project.dependencies.platform(libs.androidx.compose.bom))
                implementation(libs.androidx.compose.ui)
                implementation(libs.coil.compose)
                implementation(libs.jlibtorrent.android.arm)
                implementation(libs.jlibtorrent.android.arm64)
                implementation(libs.jlibtorrent.android.x86)
                implementation(libs.jlibtorrent.android.x64)
            }
        }

        jvmMain {
            dependencies {
            }
        }

        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.junit)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.ktor.client.mock)
                implementation(libs.ktor.server.websockets)
            }
        }
    }
}

dependencies {
    add("kspCommonMainMetadata", libs.kotlin.inject.compiler)
    add("kspAndroid", libs.kotlin.inject.compiler)
    add("kspJvm", libs.kotlin.inject.compiler)
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspJvm", libs.androidx.room.compiler)
}

