package com.pilldev.zenith.feature.player.session

import co.touchlab.kermit.Logger
import com.sun.jna.Callback
import com.sun.jna.FunctionMapper
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.ConcurrentHashMap

internal fun interface NativeMediaCommandCallback : Callback {
    fun invoke(
        command: Int,
        value: Double,
    )
}

internal interface ZenithNativeMediaLibrary : Library {
    fun zenithMediaCreate(callback: NativeMediaCommandCallback): Pointer?

    fun zenithMediaDestroy(context: Pointer)

    fun zenithMediaUpdateMetadata(
        context: Pointer,
        title: String?,
        subtitle: String?,
    )

    fun zenithMediaUpdateState(
        context: Pointer,
        status: Int,
        positionMillis: Long,
        durationMillis: Long,
        speed: Double,
        commandMask: Long,
    )
}

internal interface NativeMediaBridgeBackend {
    fun create(callback: NativeMediaCommandCallback): Pointer?

    fun destroy(context: Pointer)

    fun updateMetadata(
        context: Pointer,
        title: String?,
        subtitle: String?,
    )

    fun updateState(
        context: Pointer,
        status: Int,
        positionMillis: Long,
        durationMillis: Long,
        speed: Double,
        commandMask: Long,
    )
}

internal class JnaNativeMediaBridgeBackend(
    private val platform: String,
) : NativeMediaBridgeBackend {
    private val library: ZenithNativeMediaLibrary? by lazy { loadLibrary(platform) }

    override fun create(callback: NativeMediaCommandCallback): Pointer? = library?.zenithMediaCreate(callback)

    override fun destroy(context: Pointer) {
        library?.zenithMediaDestroy(context)
    }

    override fun updateMetadata(
        context: Pointer,
        title: String?,
        subtitle: String?,
    ) {
        library?.zenithMediaUpdateMetadata(context, title, subtitle)
    }

    override fun updateState(
        context: Pointer,
        status: Int,
        positionMillis: Long,
        durationMillis: Long,
        speed: Double,
        commandMask: Long,
    ) {
        library?.zenithMediaUpdateState(
            context = context,
            status = status,
            positionMillis = positionMillis,
            durationMillis = durationMillis,
            speed = speed,
            commandMask = commandMask,
        )
    }

    private companion object {
        val loadedLibraries = ConcurrentHashMap<String, ZenithNativeMediaLibrary>()
        val snakeCaseMapper =
            FunctionMapper { _, method ->
                method.name.replace(Regex("([a-z])([A-Z])"), "$1_$2").lowercase()
            }

        fun loadLibrary(platform: String): ZenithNativeMediaLibrary? =
            loadedLibraries[platform] ?: runCatching {
                val fileName =
                    when (platform) {
                        "darwin" -> "libzenith_media_bridge.dylib"
                        "windows" -> "zenith_media_bridge.dll"
                        else -> return null
                    }
                val overrideDir = System.getProperty("zenith.media.native.dir")?.trim()?.takeIf { it.isNotEmpty() }
                val overrideFile = overrideDir?.let { File(it, fileName) }?.takeIf(File::isFile)
                val targetFile = overrideFile ?: extractBundled(platform, fileName) ?: return null
                val options = mapOf(Library.OPTION_FUNCTION_MAPPER to snakeCaseMapper)
                Native.load(targetFile.absolutePath, ZenithNativeMediaLibrary::class.java, options).also {
                    loadedLibraries[platform] = it
                }
            }.getOrNull()

        fun extractBundled(
            platform: String,
            fileName: String,
        ): File? {
            val arch =
                when (System.getProperty("os.arch").orEmpty().lowercase()) {
                    "aarch64", "arm64" -> "aarch64"
                    "x86_64", "amd64" -> "x86-64"
                    else -> return null
                }
            val resourcePath = "/$platform-$arch/$fileName"
            val stream = JnaNativeMediaBridgeBackend::class.java.getResourceAsStream(resourcePath) ?: return null
            val tempDir = Files.createTempDirectory("zenith-media-bridge-")
            val dest = tempDir.resolve(fileName)
            stream.use { Files.copy(it, dest, StandardCopyOption.REPLACE_EXISTING) }
            dest.toFile().deleteOnExit()
            tempDir.toFile().deleteOnExit()
            return dest.toFile()
        }
    }
}

/**
 * Desktop [PlatformMediaSession] backed by a native JNA bridge DLL/dylib
 * (Windows SMTC or macOS MediaPlayer). Degrades safely to no-op if the bridge is absent.
 */
internal class NativeBridgeMediaSession(
    private val platform: String,
    private val backend: NativeMediaBridgeBackend = JnaNativeMediaBridgeBackend(platform),
) : PlatformMediaSession {
    private val logger = Logger.withTag("DesktopMediaBridge")

    @Volatile private var nativeContext: Pointer? = null

    @Volatile private var commandHandler: ((MediaSessionCommand) -> Unit)? = null

    private var callbackRef: NativeMediaCommandCallback? = null

    val isActive: Boolean
        get() = nativeContext != null

    @Synchronized
    override fun activate(onCommand: (MediaSessionCommand) -> Unit) {
        commandHandler = onCommand
        if (nativeContext != null) return
        val callback =
            NativeMediaCommandCallback { command, value ->
                mapCommand(command, value)?.let { cmd -> commandHandler?.invoke(cmd) }
            }
        callbackRef = callback
        nativeContext =
            runCatching { backend.create(callback) }
                .onFailure { error ->
                    logger.w(error) { "Native media bridge ($platform) unavailable" }
                }.getOrNull()
        if (nativeContext == null) {
            callbackRef = null
        }
    }

    override fun updateMetadata(metadata: MediaSessionMetadata?) {
        val ctx = nativeContext ?: return
        val title = metadata?.title
        val subtitle =
            metadata?.let {
                if (it.subtitle.isNotBlank()) "Ep. ${it.episodeNumber} • ${it.subtitle}" else "Ep. ${it.episodeNumber}"
            }
        runCatching { backend.updateMetadata(ctx, title, subtitle) }.let { }
    }

    override fun updatePlaybackState(state: MediaSessionPlaybackState) {
        val ctx = nativeContext ?: return
        val status = if (state.isPlaying) STATUS_PLAYING else STATUS_PAUSED
        val mask = buildCommandMask(state)
        runCatching {
            backend.updateState(
                context = ctx,
                status = status,
                positionMillis = state.positionMs,
                durationMillis = state.durationMs,
                speed = state.speed.toDouble(),
                commandMask = mask,
            )
        }.let { }
    }

    @Synchronized
    override fun deactivate() {
        val ctx = nativeContext ?: run {
            commandHandler = null
            callbackRef = null
            return
        }
        nativeContext = null
        commandHandler = null
        callbackRef = null
        runCatching { backend.destroy(ctx) }.let { }
    }

    internal companion object {
        const val CMD_PLAY = 0
        const val CMD_PAUSE = 1
        const val CMD_TOGGLE = 2
        const val CMD_STOP = 3
        const val CMD_SEEK_TO = 4
        const val CMD_SEEK_BY = 5
        const val CMD_NEXT = 6
        const val CMD_PREVIOUS = 7

        const val STATUS_PLAYING = 2
        const val STATUS_PAUSED = 3

        fun buildCommandMask(state: MediaSessionPlaybackState): Long {
            var mask =
                (1L shl CMD_PLAY) or
                    (1L shl CMD_PAUSE) or
                    (1L shl CMD_TOGGLE) or
                    (1L shl CMD_STOP) or
                    (1L shl CMD_SEEK_TO) or
                    (1L shl CMD_SEEK_BY)
            if (state.canGoNext) mask = mask or (1L shl CMD_NEXT)
            if (state.canGoPrevious) mask = mask or (1L shl CMD_PREVIOUS)
            return mask
        }

        fun mapCommand(
            command: Int,
            value: Double,
        ): MediaSessionCommand? =
            when (command) {
                CMD_PLAY -> MediaSessionCommand.Play
                CMD_PAUSE -> MediaSessionCommand.Pause
                CMD_TOGGLE -> MediaSessionCommand.TogglePlayPause
                CMD_STOP -> MediaSessionCommand.Stop
                CMD_SEEK_TO -> MediaSessionCommand.SeekTo(value.toLong().coerceAtLeast(0L))
                CMD_SEEK_BY -> MediaSessionCommand.SeekBy(value.toLong())
                CMD_NEXT -> MediaSessionCommand.NextEpisode
                CMD_PREVIOUS -> MediaSessionCommand.PreviousEpisode
                else -> null
            }
    }
}
