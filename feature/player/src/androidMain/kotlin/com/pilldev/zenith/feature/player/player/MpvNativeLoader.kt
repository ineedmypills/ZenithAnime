package com.pilldev.zenith.feature.player.player

import co.touchlab.kermit.Logger
import java.util.concurrent.atomic.AtomicBoolean

public object MpvNativeLoader {
    private val isLoaded = AtomicBoolean(false)
    private val logger = Logger.withTag("MpvNativeLoader")

    private val requiredLibraries = listOf(
        "c++_shared",
        "xml2",
        "avutil",
        "swresample",
        "avcodec",
        "swscale",
        "avformat",
        "avfilter",
        "avdevice",
        "mpv",
        "player",
    )

    public fun loadLibraries() {
        if (isLoaded.get()) return

        synchronized(this) {
            if (isLoaded.get()) return

            for (lib in requiredLibraries) {
                try {
                    System.loadLibrary(lib)
                    logger.d { "Successfully loaded native library: $lib" }
                } catch (e: UnsatisfiedLinkError) {
                    logger.e(e) { "Failed to load native library: $lib" }
                } catch (e: Throwable) {
                    logger.e(e) { "Unexpected error loading native library: $lib" }
                }
            }

            isLoaded.set(true)
        }
    }
}
