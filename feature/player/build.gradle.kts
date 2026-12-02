import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject

plugins {
    id("zenith.multiplatform.library")
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(project(":core:domain"))
                implementation(project(":core:di"))
                implementation(project(":core:ui"))
                implementation(libs.decompose)
                implementation(libs.decompose.compose)
                implementation(libs.mvikotlin)
                implementation(libs.mvikotlin.main)
                implementation(libs.mvikotlin.extensions.coroutines)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlin.inject.runtime)
                implementation(libs.okio)

                // Haze backdrop blur
                implementation(libs.haze)
                implementation(libs.haze.blur)
                implementation(libs.haze.blur.material3)

                // Compose & Material 3 from catalog
                implementation(libs.compose.ui)
                implementation(libs.compose.foundation)
                implementation(libs.compose.runtime)
                implementation(libs.compose.material3)
                implementation(libs.compose.material.icons.extended)
                implementation(libs.kotlinx.collections.immutable)
            }
        }

        getByName("androidMain") {
            dependencies {
                implementation(project.dependencies.platform(libs.androidx.compose.bom))
                implementation(libs.androidx.activity.compose)
                implementation("androidx.window:window:1.5.0")
                implementation(libs.coil.compose)
                implementation(libs.mpv.android.lib)
            }
        }

        jvmMain {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.coil.compose)
                implementation(libs.kotlinx.coroutines.swing)
                implementation(libs.jna)
                implementation(libs.jna.platform)
                implementation(libs.dbus.java.core)
                runtimeOnly(libs.dbus.java.transport.native.unixsocket)
            }
        }

        getByName("commonTest") {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.turbine)
            }
        }

        jvmTest {
            dependencies {
                implementation(libs.junit)
            }
        }

        getByName("androidHostTest") {
            dependencies {
                implementation(libs.junit)
            }
        }
    }
}

dependencies {
    add("kspCommonMainMetadata", libs.kotlin.inject.compiler)
    add("kspAndroid", libs.kotlin.inject.compiler)
    add("kspJvm", libs.kotlin.inject.compiler)
}

@DisableCachingByDefault(because = "Compiles optional host-specific native media bridge")
abstract class CompileNativeMediaBridgeTask : DefaultTask() {
    @get:Inject
    abstract val execOperations: ExecOperations

    @get:InputFile
    abstract val sourceFile: RegularFileProperty

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @get:Optional
    @get:OutputDirectory
    abstract val intermediateDir: DirectoryProperty

    @get:Input
    abstract val commandArgs: ListProperty<String>

    @get:Input
    abstract val bridgeEnabled: Property<Boolean>

    @TaskAction
    fun compile() {
        if (!bridgeEnabled.get()) return
        outputFile.get().asFile.parentFile.mkdirs()
        intermediateDir.orNull?.asFile?.mkdirs()
        execOperations.exec {
            commandLine(commandArgs.get())
        }
    }
}

val generatedMediaBridgeResources = layout.buildDirectory.dir("generated/mediaBridgeResources/jvmMain")
val osNameProp = System.getProperty("os.name").orEmpty()
val isMacHost = osNameProp.startsWith("Mac", ignoreCase = true)
val isWinHost = osNameProp.startsWith("Windows", ignoreCase = true)

val macosBridgeSource = layout.projectDirectory.file("src/jvmMain/native/macos_media_bridge.m")
val macosBridgeTasks =
    mapOf("arm64" to "darwin-aarch64", "x86_64" to "darwin-x86-64").map { (arch, dir) ->
        val outFileProvider = generatedMediaBridgeResources.map { it.file("$dir/libzenith_media_bridge.dylib") }
        tasks.register<CompileNativeMediaBridgeTask>(
            "compileMacos${arch.replace("_", "").replaceFirstChar(Char::uppercaseChar)}MediaBridge",
        ) {
            val outFile = outFileProvider.get().asFile
            val srcFile = macosBridgeSource.asFile
            sourceFile.set(macosBridgeSource)
            outputFile.set(outFileProvider)
            bridgeEnabled.set(isMacHost && srcFile.isFile)
            commandArgs.set(
                listOf(
                    "xcrun",
                    "clang",
                    "-fobjc-arc",
                    "-fblocks",
                    "-dynamiclib",
                    "-arch",
                    arch,
                    "-mmacosx-version-min=10.15",
                    "-framework",
                    "Foundation",
                    "-framework",
                    "AppKit",
                    "-framework",
                    "MediaPlayer",
                    srcFile.absolutePath,
                    "-Wl,-install_name,@rpath/libzenith_media_bridge.dylib",
                    "-o",
                    outFile.absolutePath,
                ),
            )
        }
    }

val windowsCppWinRtIncludeDir =
    if (isWinHost) {
        val sdkRoot = System.getenv("WindowsSdkDir")?.let(::file)?.resolve("Include")
        val sdkVer = System.getenv("WindowsSDKVersion")?.trimEnd('\\', '/')
        sdkVer?.let { sdkRoot?.resolve(it)?.resolve("cppwinrt") }?.takeIf { it.resolve("winrt/base.h").isFile }
            ?: sdkRoot?.listFiles()?.filter { it.resolve("cppwinrt/winrt/base.h").isFile }?.maxByOrNull { it.name }?.resolve("cppwinrt")
    } else {
        null
    }

val windowsBridgeSource = layout.projectDirectory.file("src/jvmMain/native/windows_smtc_bridge.cpp")
val windowsBridgeTask =
    tasks.register<CompileNativeMediaBridgeTask>("compileWindowsX8664MediaBridge") {
        val outFileProvider = generatedMediaBridgeResources.map { it.file("windows-x86-64/zenith_media_bridge.dll") }
        val objDirProvider = layout.buildDirectory.dir("intermediates/mediaBridge/windows-x86-64")
        val outFile = outFileProvider.get().asFile
        val objDir = objDirProvider.get().asFile
        val srcFile = windowsBridgeSource.asFile
        val includePath = windowsCppWinRtIncludeDir?.absolutePath
        sourceFile.set(windowsBridgeSource)
        outputFile.set(outFileProvider)
        intermediateDir.set(objDirProvider)
        bridgeEnabled.set(isWinHost && includePath != null && srcFile.isFile)
        commandArgs.set(
            listOf(
                "cl",
                "/nologo",
                "/std:c++20",
                "/EHsc",
                "/MD",
                "/LD",
                "/DWIN32_LEAN_AND_MEAN",
                includePath?.let { "/I$it" }.orEmpty(),
                srcFile.absolutePath,
                "/Fo:${objDir.resolve("windows_smtc_bridge.obj").absolutePath}",
                "/Fe:${outFile.absolutePath}",
                "/link",
                "/IMPLIB:${objDir.resolve("zenith_media_bridge.lib").absolutePath}",
                "windowsapp.lib",
                "runtimeobject.lib",
                "ole32.lib",
                "user32.lib",
            ),
        )
    }

tasks.named<org.gradle.language.jvm.tasks.ProcessResources>("jvmProcessResources") {
    dependsOn(macosBridgeTasks)
    dependsOn(windowsBridgeTask)
    from(generatedMediaBridgeResources)
}




