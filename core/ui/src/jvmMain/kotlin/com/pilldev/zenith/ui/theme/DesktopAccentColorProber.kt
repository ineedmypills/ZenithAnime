package com.pilldev.zenith.ui.theme

import androidx.compose.ui.graphics.Color
import java.awt.Toolkit
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Result of probing the host desktop OS for a user-configured system accent color.
 */
public data class DesktopSystemAccentResult(
    val accentColor: Color?,
    val isSupported: Boolean,
)

/**
 * Probes Windows, macOS, and Linux desktop environments for the active system accent color.
 */
public object DesktopAccentColorProber {
    @Volatile
    private var cachedResult: DesktopSystemAccentResult? = null

    public fun probe(): DesktopSystemAccentResult {
        cachedResult?.let { return it }
        val os = System.getProperty("os.name").orEmpty().lowercase()
        val detected = when {
            os.contains("win") -> probeWindowsAccent()
            os.contains("mac") || os.contains("darwin") -> probeMacOsAccent()
            else -> probeLinuxAccent()
        }
        val result = DesktopSystemAccentResult(
            accentColor = detected,
            isSupported = detected != null,
        )
        cachedResult = result
        return result
    }

    internal fun clearCacheForTesting() {
        cachedResult = null
    }

    private fun probeWindowsAccent(): Color? {
        runCatching {
            val awtColor = Toolkit.getDefaultToolkit().getDesktopProperty("win.frame.activeCaptionColor")
            if (awtColor is java.awt.Color) {
                return Color(awtColor.red, awtColor.green, awtColor.blue)
            }
        }.let { }
        val regOutput = runCommand(
            listOf("reg", "query", "HKCU\\Software\\Microsoft\\Windows\\DWM", "/v", "AccentColor"),
        ) ?: return null
        val match = Regex("""0x([0-9a-fA-F]{6,8})""").find(regOutput) ?: return null
        val abgr = match.groupValues[1].toLongOrNull(16) ?: return null
        val r = (abgr and 0xFF).toInt()
        val g = ((abgr shr 8) and 0xFF).toInt()
        val b = ((abgr shr 16) and 0xFF).toInt()
        return Color(r, g, b)
    }

    private fun probeMacOsAccent(): Color? {
        val output = runCommand(listOf("defaults", "read", "-g", "AppleAccentColor"))?.trim() ?: return null
        val code = output.toIntOrNull() ?: return null
        return when (code) {
            -1 -> Color(0xFF8E8E93) // Graphite
            0 -> Color(0xFFFF3B30)  // Red
            1 -> Color(0xFFFF9500)  // Orange
            2 -> Color(0xFFFFCC00)  // Yellow
            3 -> Color(0xFF34C759)  // Green
            4 -> Color(0xFF007AFF)  // Blue
            5 -> Color(0xFFAF52DE)  // Purple
            6 -> Color(0xFFFF2D55)  // Pink
            else -> null
        }
    }

    private fun probeLinuxAccent(): Color? {
        val gnomeAccent = runCommand(listOf("gsettings", "get", "org.gnome.desktop.interface", "accent-color"))
            ?.trim()
            ?.trim('\'', '"')
        gnomeColorFromName(gnomeAccent)?.let { return it }

        val kdeGlobals = File(System.getProperty("user.home").orEmpty(), ".config/kdeglobals")
        if (kdeGlobals.isFile) {
            val accentLine = runCatching {
                kdeGlobals.readLines().firstOrNull { it.startsWith("AccentColor=", ignoreCase = true) }
            }.getOrNull()
            if (accentLine != null) {
                val parts = accentLine.substringAfter("=").split(",").mapNotNull { it.trim().toIntOrNull() }
                if (parts.size >= 3) {
                    return Color(
                        parts[0].coerceIn(0, 255),
                        parts[1].coerceIn(0, 255),
                        parts[2].coerceIn(0, 255),
                    )
                }
            }
        }
        return null
    }

    private fun gnomeColorFromName(name: String?): Color? =
        when (name?.lowercase()) {
            "blue" -> Color(0xFF3584E4)
            "teal" -> Color(0xFF2190A4)
            "green" -> Color(0xFF3A944A)
            "yellow" -> Color(0xFFC88800)
            "orange" -> Color(0xFFED5B00)
            "red" -> Color(0xFFE62D42)
            "pink" -> Color(0xFFD56199)
            "purple" -> Color(0xFF9141AC)
            "slate" -> Color(0xFF6F8396)
            else -> null
        }

    private fun runCommand(command: List<String>): String? =
        runCatching {
            val process = ProcessBuilder(command)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(750, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                return null
            }
            if (process.exitValue() != 0) return null
            process.inputStream.bufferedReader().readText()
        }.getOrNull()
}
