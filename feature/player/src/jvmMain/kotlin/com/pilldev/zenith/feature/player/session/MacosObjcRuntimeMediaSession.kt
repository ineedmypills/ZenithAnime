package com.pilldev.zenith.feature.player.session

import co.touchlab.kermit.Logger
import com.sun.jna.FunctionMapper
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer

/**
 * Pure JNA Objective-C runtime bridge for macOS `MPNowPlayingInfoCenter` when the
 * precompiled `libzenith_media_bridge.dylib` is not bundled (e.g. JAR built on Linux CI).
 */
internal class MacosObjcRuntimeMediaSession : PlatformMediaSession {
    private val logger = Logger.withTag("MacosObjcMedia")
    private var initialized = false
    private var currentTitle: String? = null
    private var currentArtist: String? = null

    private interface LibObjC : Library {
        fun objcGetClass(name: String): Pointer?

        fun selRegisterName(name: String): Pointer?

        fun objcMsgSend(
            receiver: Pointer?,
            selector: Pointer?,
        ): Pointer?

        fun objcMsgSend(
            receiver: Pointer?,
            selector: Pointer?,
            arg: String?,
        ): Pointer?

        fun objcMsgSend(
            receiver: Pointer?,
            selector: Pointer?,
            arg: Pointer?,
        ): Pointer?

        fun objcMsgSend(
            receiver: Pointer?,
            selector: Pointer?,
            arg1: Pointer?,
            arg2: Pointer?,
        ): Pointer?

        fun objcMsgSend(
            receiver: Pointer?,
            selector: Pointer?,
            value: Double,
        ): Pointer?

        fun objcMsgSend(
            receiver: Pointer?,
            selector: Pointer?,
            value: Long,
        ): Pointer?
    }

    private var objc: LibObjC? = null

    override fun activate(onCommand: (MediaSessionCommand) -> Unit) {
        if (initialized) return
        runCatching {
            Native.load("/System/Library/Frameworks/MediaPlayer.framework/MediaPlayer", Library::class.java)
            val mapper =
                FunctionMapper { _, method ->
                    when (method.name) {
                        "objcGetClass" -> "objc_getClass"
                        "selRegisterName" -> "sel_registerName"
                        "objcMsgSend" -> "objc_msgSend"
                        else -> method.name
                    }
                }
            objc = Native.load("objc.A", LibObjC::class.java, mapOf(Library.OPTION_FUNCTION_MAPPER to mapper))
            initialized = objc != null
        }.onFailure { error ->
            logger.w(error) { "macOS MediaPlayer.framework unavailable via JNA" }
        }
    }

    override fun updateMetadata(metadata: MediaSessionMetadata?) {
        if (!initialized) return
        currentTitle = metadata?.title
        currentArtist =
            metadata?.let {
                if (it.subtitle.isNotBlank()) "Ep. ${it.episodeNumber} • ${it.subtitle}" else "Ep. ${it.episodeNumber}"
            }
        pushNowPlayingInfo(positionMs = 0L, durationMs = 0L, rate = 0.0, playbackState = 0L)
    }

    override fun updatePlaybackState(state: MediaSessionPlaybackState) {
        if (!initialized) return
        val rate = if (state.isPlaying) state.speed.toDouble() else 0.0
        val mpState = if (state.isPlaying) 1L else 2L
        pushNowPlayingInfo(state.positionMs, state.durationMs, rate, mpState)
    }

    override fun deactivate() {
        if (!initialized) return
        val lib = objc ?: return
        runCatching {
            val center = getDefaultCenter(lib) ?: return
            val setInfoSel = lib.selRegisterName("setNowPlayingInfo:")
            lib.objcMsgSend(center, setInfoSel, null as Pointer?)
        }.let { }
        currentTitle = null
        currentArtist = null
        initialized = false
    }

    private fun pushNowPlayingInfo(
        positionMs: Long,
        durationMs: Long,
        rate: Double,
        playbackState: Long,
    ) {
        val lib = objc ?: return
        runCatching {
            val center = getDefaultCenter(lib) ?: return
            val dictCls = lib.objcGetClass("NSMutableDictionary") ?: return
            val dict = lib.objcMsgSend(dictCls, lib.selRegisterName("dictionary")) ?: return
            val setObjSel = lib.selRegisterName("setObject:forKey:")
            val nsNumberCls = lib.objcGetClass("NSNumber") ?: return
            val nsDoubleSel = lib.selRegisterName("numberWithDouble:")

            currentTitle?.let { title ->
                lib.objcMsgSend(dict, setObjSel, nsString(lib, title), nsString(lib, "title"))
            }
            currentArtist?.let { artist ->
                lib.objcMsgSend(dict, setObjSel, nsString(lib, artist), nsString(lib, "artist"))
            }
            val posNum = lib.objcMsgSend(nsNumberCls, nsDoubleSel, positionMs.coerceAtLeast(0L) / 1000.0)
            lib.objcMsgSend(dict, setObjSel, posNum, nsString(lib, "MPNowPlayingInfoPropertyElapsedPlaybackTime"))
            if (durationMs > 0L) {
                val durNum = lib.objcMsgSend(nsNumberCls, nsDoubleSel, durationMs / 1000.0)
                lib.objcMsgSend(dict, setObjSel, durNum, nsString(lib, "playbackDuration"))
            }
            val rateNum = lib.objcMsgSend(nsNumberCls, nsDoubleSel, rate)
            lib.objcMsgSend(dict, setObjSel, rateNum, nsString(lib, "MPNowPlayingInfoPropertyPlaybackRate"))

            lib.objcMsgSend(center, lib.selRegisterName("setNowPlayingInfo:"), dict)
            lib.objcMsgSend(center, lib.selRegisterName("setPlaybackState:"), playbackState)
        }.let { }
    }

    private fun getDefaultCenter(lib: LibObjC): Pointer? {
        val centerCls = lib.objcGetClass("MPNowPlayingInfoCenter") ?: return null
        return lib.objcMsgSend(centerCls, lib.selRegisterName("defaultCenter"))
    }

    private fun nsString(
        lib: LibObjC,
        value: String,
    ): Pointer? {
        val cls = lib.objcGetClass("NSString") ?: return null
        return lib.objcMsgSend(cls, lib.selRegisterName("stringWithUTF8String:"), value)
    }
}
