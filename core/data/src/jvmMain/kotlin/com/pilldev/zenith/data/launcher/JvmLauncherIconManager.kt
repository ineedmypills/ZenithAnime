package com.pilldev.zenith.data.launcher

import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.service.LauncherIconManager
import java.awt.Color
import java.awt.RenderingHints
import java.awt.Taskbar
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage

public class JvmLauncherIconManager : LauncherIconManager {
    override fun updateLauncherIcon(iconName: String) {
        try {
            if (!Taskbar.isTaskbarSupported()) return
            val taskbar = Taskbar.getTaskbar()
            if (!taskbar.isSupported(Taskbar.Feature.ICON_IMAGE)) return

            val image = generateIconImage(iconName)
            taskbar.iconImage = image
            Logger.d { "JvmLauncherIconManager: Desktop taskbar icon updated to $iconName" }
        } catch (e: Exception) {
            Logger.w(e) { "JvmLauncherIconManager: Could not update taskbar icon for $iconName" }
        }
    }

    private fun generateIconImage(iconName: String): BufferedImage {
        val size = 128
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g2 = image.createGraphics()
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            val isDark = iconName.contains("inverted")
            val isSecondary = iconName.startsWith("secondary")

            val bg =
                when {
                    isDark -> Color(0x1C, 0x1B, 0x1F)
                    isSecondary -> Color(0x4A, 0x44, 0x58)
                    else -> Color(0x67, 0x50, 0xA4)
                }
            val fg =
                when {
                    isDark -> Color(0xD0, 0xBC, 0xFF)
                    isSecondary -> Color(0xE8, 0xDE, 0xF8)
                    else -> Color(0xFF, 0xFF, 0xFF)
                }

            g2.color = bg
            g2.fill(RoundRectangle2D.Float(8f, 8f, (size - 16).toFloat(), (size - 16).toFloat(), 32f, 32f))

            g2.color = fg
            val polyX = intArrayOf(36, 92, 92, 54, 92, 92, 36, 36, 74, 36)
            val polyY = intArrayOf(36, 36, 48, 80, 80, 92, 92, 80, 48, 48)
            g2.fillPolygon(polyX, polyY, polyX.size)
        } finally {
            g2.dispose()
        }
        return image
    }
}
