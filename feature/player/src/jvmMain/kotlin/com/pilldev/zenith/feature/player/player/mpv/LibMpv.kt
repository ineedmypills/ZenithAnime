package com.pilldev.zenith.feature.player.player.mpv

import com.sun.jna.Callback
import com.sun.jna.FunctionMapper
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure

public interface LibMpv : Library {
    public companion object {
        public const val MPV_FORMAT_NONE: Int = 0
        public const val MPV_FORMAT_STRING: Int = 1
        public const val MPV_FORMAT_OSD_STRING: Int = 2
        public const val MPV_FORMAT_FLAG: Int = 3
        public const val MPV_FORMAT_INT64: Int = 4
        public const val MPV_FORMAT_DOUBLE: Int = 5
        public const val MPV_FORMAT_NODE: Int = 6

        public const val MPV_EVENT_NONE: Int = 0
        public const val MPV_EVENT_SHUTDOWN: Int = 1
        public const val MPV_EVENT_LOG_MESSAGE: Int = 2
        public const val MPV_EVENT_START_FILE: Int = 6
        public const val MPV_EVENT_END_FILE: Int = 7
        public const val MPV_EVENT_FILE_LOADED: Int = 8
        public const val MPV_EVENT_TRACKS_CHANGED: Int = 9
        public const val MPV_EVENT_TRACK_SWITCHED: Int = 10
        public const val MPV_EVENT_IDLE: Int = 11
        public const val MPV_EVENT_PAUSE: Int = 12
        public const val MPV_EVENT_UNPAUSE: Int = 13
        public const val MPV_EVENT_PLAYBACK_RESTART: Int = 21
        public const val MPV_EVENT_PROPERTY_CHANGE: Int = 22

        public const val MPV_RENDER_PARAM_INVALID: Int = 0
        public const val MPV_RENDER_PARAM_API_TYPE: Int = 1
        public const val MPV_RENDER_PARAM_OPENGL_INIT_PARAMS: Int = 2
        public const val MPV_RENDER_PARAM_OPENGL_FBO: Int = 3
        public const val MPV_RENDER_PARAM_FLIP_Y: Int = 4
        public const val MPV_RENDER_PARAM_DEPTH: Int = 5
        public const val MPV_RENDER_PARAM_ICC_PROFILE: Int = 6
        public const val MPV_RENDER_PARAM_AMBIENT_LIGHT: Int = 7
        public const val MPV_RENDER_PARAM_X11_DISPLAY: Int = 8
        public const val MPV_RENDER_PARAM_WL_DISPLAY: Int = 9
        public const val MPV_RENDER_PARAM_ADVANCED_CONTROL: Int = 10
        public const val MPV_RENDER_PARAM_NEXT_FRAME_INFO: Int = 11
        public const val MPV_RENDER_PARAM_BLOCK_FOR_TARGET_TIME: Int = 12
        public const val MPV_RENDER_PARAM_SKIP_RENDERING: Int = 13
        public const val MPV_RENDER_PARAM_SW_SIZE: Int = 17
        public const val MPV_RENDER_PARAM_SW_FORMAT: Int = 18
        public const val MPV_RENDER_PARAM_SW_STRIDE: Int = 19
        public const val MPV_RENDER_PARAM_SW_POINTER: Int = 20

        public const val MPV_RENDER_API_TYPE_OPENGL: String = "opengl"
        public const val MPV_RENDER_API_TYPE_SW: String = "sw"
        public const val MPV_RENDER_UPDATE_FRAME: Long = 1L

        private val mapper = FunctionMapper { _, method ->
            method.name.replace(Regex("([a-z])([A-Z])"), "$1_$2").lowercase()
        }

        private val isWindows = System.getProperty("os.name", "").lowercase().contains("windows")

        private val options: Map<String, Any> = buildMap {
            put(Library.OPTION_FUNCTION_MAPPER, mapper)
            if (!isWindows) {
                // RTLD_LAZY (1) without RTLD_GLOBAL (0x100 on Linux, 0x8 on macOS).
                // Prevents libmpv's dependent libraries (such as libmujs.so) from leaking symbols
                // like js_malloc into the process global symbol table, which collides with QuickJS.
                put(Library.OPTION_OPEN_FLAGS, 1)
            }
        }

        private var xErrorHandler: LibX11.XErrorHandler? = null

        @Suppress("UNCHECKED_CAST")
        public fun createRenderParams(vararg params: Pair<Int, Pointer?>): Array<MpvRenderParamStructure?> {
            val count = params.size + 1
            val array = MpvRenderParamStructure().toArray(count) as Array<MpvRenderParamStructure>
            for (i in params.indices) {
                array[i].type = params[i].first
                array[i].data = params[i].second
            }
            array[count - 1].type = MPV_RENDER_PARAM_INVALID
            array[count - 1].data = null
            return array as Array<MpvRenderParamStructure?>
        }

        public val INSTANCE: LibMpv? by lazy {
            try {
                try {
                    val libC = Native.load("c", LibC::class.java)
                    libC.setlocale(1, "C")
                } catch (_: Throwable) {
                }
                try {
                    val isLinux = System.getProperty("os.name", "").lowercase().contains("linux")
                    if (isLinux) {
                        val x11Options = mapOf(
                            Library.OPTION_FUNCTION_MAPPER to FunctionMapper { _, method ->
                                if (method.name == "setXErrorHandler") "XSetErrorHandler" else method.name
                            },
                        )
                        val libX11 = Native.load("X11", LibX11::class.java, x11Options)
                        val handler = LibX11.XErrorHandler { _, _ -> 0 }
                        xErrorHandler = handler
                        libX11.setXErrorHandler(handler)
                    }
                } catch (_: Throwable) {
                }

                // Priority cascading search:
                // 1. Explicit property override
                val customPath = System.getProperty("zenith.mpv.path")
                if (!customPath.isNullOrBlank()) {
                    runCatching { Native.load(customPath, LibMpv::class.java, options) }.getOrNull()?.let { return@lazy it }
                }

                // 2. Standard system library candidates
                val candidates = listOf("mpv", "mpv-2", "libmpv", "libmpv.so.2", "libmpv.so", "mpv-1")
                for (candidate in candidates) {
                    val loaded = runCatching { Native.load(candidate, LibMpv::class.java, options) }.getOrNull()
                    if (loaded != null) return@lazy loaded
                }

                // 3. Bundled resource/runtime paths
                val userDir = System.getProperty("user.dir", ".")
                val appDir = System.getProperty("compose.application.resources.dir") ?: "$userDir/lib"
                val bundledPaths = listOf(
                    "$appDir/libmpv.so.2",
                    "$appDir/libmpv.so",
                    "$appDir/mpv.dll",
                    "$appDir/libmpv.2.dylib",
                    "$appDir/libmpv.dylib",
                    "$userDir/libmpv.so.2",
                    "$userDir/mpv.dll",
                )
                for (path in bundledPaths) {
                    val loaded = runCatching { Native.load(path, LibMpv::class.java, options) }.getOrNull()
                    if (loaded != null) return@lazy loaded
                }
                null
            } catch (_: Throwable) {
                null
            }
        }
    }

    public interface LibC : Library {
        public fun setlocale(
            category: Int,
            locale: String?
        ): String?
    }

    public interface LibX11 : Library {
        public fun setXErrorHandler(handler: XErrorHandler?): Pointer?

        public fun interface XErrorHandler : Callback {
            public fun apply(
                display: Pointer?,
                event: Pointer?
            ): Int
        }
    }

    public fun mpvCreate(): Pointer?

    public fun mpvInitialize(ctx: Pointer?): Int

    public fun mpvDestroy(ctx: Pointer?)

    public fun mpvTerminateDestroy(ctx: Pointer?)

    public fun mpvCommand(
        ctx: Pointer?,
        args: Array<String?>
    ): Int

    public fun mpvCommandString(
        ctx: Pointer?,
        args: String?
    ): Int

    public fun mpvSetOptionString(
        ctx: Pointer?,
        name: String?,
        data: String?
    ): Int

    public fun mpvGetPropertyString(
        ctx: Pointer?,
        name: String?
    ): Pointer?

    public fun mpvSetPropertyString(
        ctx: Pointer?,
        name: String?,
        data: String?
    ): Int

    public fun mpvObserveProperty(
        ctx: Pointer?,
        replyUserdata: Long,
        name: String?,
        format: Int
    ): Int

    public fun mpvUnobserveProperty(
        ctx: Pointer?,
        registeredReplyUserdata: Long
    ): Int

    public fun mpvWaitEvent(
        ctx: Pointer?,
        timeout: Double
    ): MpvEventStructure.ByReference?

    public fun mpvWakeup(ctx: Pointer?)

    public fun mpvRequestLogMessages(
        ctx: Pointer?,
        minLevel: String?
    ): Int

    public fun mpvFree(data: Pointer?)

    public fun mpvErrorString(error: Int): String?

    public fun mpvRenderContextCreate(
        res: com.sun.jna.ptr.PointerByReference?,
        mpv: Pointer?,
        params: Array<MpvRenderParamStructure?>?
    ): Int

    public fun mpvRenderContextSetUpdateCallback(
        ctx: Pointer?,
        callback: MpvRenderUpdateCallback?,
        cbCtx: Pointer?
    )

    public fun mpvRenderContextRender(
        ctx: Pointer?,
        params: Array<MpvRenderParamStructure?>?
    ): Int

    public fun mpvRenderContextFree(ctx: Pointer?)

    public fun mpvRenderContextUpdate(ctx: Pointer?): Long
}

public fun interface MpvRenderUpdateCallback : com.sun.jna.Callback {
    public fun invoke(cbCtx: Pointer?)
}

@Structure.FieldOrder("type", "data")
public open class MpvRenderParamStructure : Structure() {
    @JvmField public var type: Int = 0

    @JvmField public var data: Pointer? = null
}

@Structure.FieldOrder("eventId", "error", "replyUserdata", "data")
public open class MpvEventStructure : Structure() {
    public class ByReference :
        MpvEventStructure(),
        Structure.ByReference

    @JvmField public var eventId: Int = 0

    @JvmField public var error: Int = 0

    @JvmField public var replyUserdata: Long = 0

    @JvmField public var data: Pointer? = null
}

@Structure.FieldOrder("name", "format", "data")
public open class MpvEventPropertyStructure(
    p: Pointer? = null
) : Structure(p) {
    public class ByReference :
        MpvEventPropertyStructure(),
        Structure.ByReference

    @JvmField public var name: String? = null

    @JvmField public var format: Int = 0

    @JvmField public var data: Pointer? = null

    init {
        if (p != null) {
            read()
        }
    }
}

@Structure.FieldOrder("getProcAddress", "getProcAddressCtx")
public open class MpvOpenGLInitParamsStructure : Structure() {
    public fun interface OpenGlGetProcAddressCallback : Callback {
        public fun invoke(
            ctx: Pointer?,
            name: String?
        ): Pointer?
    }

    @JvmField public var getProcAddress: OpenGlGetProcAddressCallback? = null

    @JvmField public var getProcAddressCtx: Pointer? = null
}

@Structure.FieldOrder("fbo", "w", "h", "internalFormat")
public open class MpvOpenGLFboStructure : Structure() {
    @JvmField public var fbo: Int = 0

    @JvmField public var w: Int = 0

    @JvmField public var h: Int = 0

    @JvmField public var internalFormat: Int = 0
}

@Structure.FieldOrder("reason", "error", "playlistEntryId", "playlistInsertId", "playlistInsertNumEntries")
public open class MpvEventEndFileStructure(
    p: Pointer? = null
) : Structure(p) {
    @JvmField public var reason: Int = 0

    @JvmField public var error: Int = 0

    @JvmField public var playlistEntryId: Long = 0

    @JvmField public var playlistInsertId: Long = 0

    @JvmField public var playlistInsertNumEntries: Int = 0

    init {
        if (p != null) {
            read()
        }
    }
}

@Structure.FieldOrder("prefix", "level", "text", "logLevel")
public open class MpvEventLogMessageStructure(
    p: Pointer? = null
) : Structure(p) {
    @JvmField public var prefix: Pointer? = null

    @JvmField public var level: Pointer? = null

    @JvmField public var text: Pointer? = null

    @JvmField public var logLevel: Int = 0

    init {
        if (p != null) {
            read()
        }
    }
}
