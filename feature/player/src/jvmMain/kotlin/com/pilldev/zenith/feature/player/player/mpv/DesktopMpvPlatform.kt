package com.pilldev.zenith.feature.player.player.mpv

internal object DesktopMpvPlatform : MpvPlatform {
    override val isMobile: Boolean = false
    override val isGpuNext: Boolean = true

    override val pathListSeparator: Char =
        if (System.getProperty("os.name", "").lowercase().contains("win")) ';' else ':'

    override fun baseOptions(): List<Pair<String, String>> {
        val isLinux = System.getProperty("os.name", "").lowercase().contains("linux")
        return listOf(
            "vo" to "gpu-next,gpu,auto",
            "gpu-context" to if (isLinux) "x11egl,x11vk,x11,auto" else "auto",
        )
    }
}
