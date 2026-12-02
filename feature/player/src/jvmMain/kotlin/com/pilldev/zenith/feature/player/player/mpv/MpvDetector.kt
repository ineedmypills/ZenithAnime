package com.pilldev.zenith.feature.player.player.mpv

import java.io.File

public data class MpvInstallGuide(
    val isInstalled: Boolean,
    val isLibMpvAvailable: Boolean,
    val isBinaryAvailable: Boolean,
    val osName: String,
    val installCommand: String,
    val manualInstructions: String,
)

public object MpvDetector {
    private var cachedGuide: MpvInstallGuide? = null

    public fun getGuide(forceRefresh: Boolean = false): MpvInstallGuide {
        val existing = cachedGuide
        if (!forceRefresh && existing != null) {
            return existing
        }

        val libAvailable = isLibMpvAvailable()
        val binAvailable = isBinaryAvailable()
        val isInstalled = libAvailable

        val osProperty = System.getProperty("os.name", "").lowercase()
        val guide =
            when {
                osProperty.contains("linux") -> createLinuxGuide(isInstalled, libAvailable, binAvailable)
                osProperty.contains("mac") || osProperty.contains("darwin") -> createMacGuide(isInstalled, libAvailable, binAvailable)
                osProperty.contains("win") -> createWindowsGuide(isInstalled, libAvailable, binAvailable)
                else -> createGenericGuide(isInstalled, libAvailable, binAvailable)
            }

        cachedGuide = guide
        return guide
    }

    public fun isLibMpvAvailable(): Boolean =
        try {
            LibMpv.INSTANCE != null
        } catch (_: Throwable) {
            false
        }

    public fun isBinaryAvailable(): Boolean {
        val pathDirs = System.getenv("PATH")?.split(File.pathSeparator) ?: emptyList()
        val binaryNames = if (System.getProperty("os.name", "").lowercase().contains("win")) {
            listOf("mpv.exe", "mpv.com")
        } else {
            listOf("mpv")
        }

        for (dir in pathDirs) {
            for (name in binaryNames) {
                val file = File(dir, name)
                if (file.exists() && file.canExecute()) {
                    return true
                }
            }
        }
        // Fallback common locations
        val commonLocations = listOf("/usr/bin/mpv", "/usr/local/bin/mpv", "/opt/homebrew/bin/mpv")
        return commonLocations.any { File(it).exists() }
    }

    private fun createLinuxGuide(
        isInstalled: Boolean,
        libAvailable: Boolean,
        binAvailable: Boolean,
    ): MpvInstallGuide {
        val osReleaseFile = File("/etc/os-release")
        val osInfo = if (osReleaseFile.exists()) {
            runCatching { osReleaseFile.readText() }.getOrDefault("")
        } else {
            ""
        }

        val (cmd, name) = when {
            osInfo.contains("ID=arch") || osInfo.contains("ID_LIKE=arch") || osInfo.contains("ID=manjaro") || osInfo.contains("ID=endeavouros") -> {
                "sudo pacman -S mpv" to "Arch Linux / Manjaro"
            }
            osInfo.contains("ID=ubuntu") || osInfo.contains("ID=debian") || osInfo.contains("ID=linuxmint") || osInfo.contains("ID=pop") || osInfo.contains("ID_LIKE=debian") || osInfo.contains("ID_LIKE=ubuntu") -> {
                "sudo apt update && sudo apt install -y libmpv-dev mpv" to "Ubuntu / Debian / Mint"
            }
            osInfo.contains("ID=fedora") || osInfo.contains("ID=rhel") || osInfo.contains("ID=nobara") || osInfo.contains("ID_LIKE=fedora") -> {
                "sudo dnf install -y mpv-libs-devel mpv" to "Fedora / RHEL"
            }
            osInfo.contains("ID=opensuse") || osInfo.contains("ID_LIKE=suse") -> {
                "sudo zypper in -y mpv-devel mpv" to "openSUSE"
            }
            osInfo.contains("ID=alpine") -> {
                "apk add mpv-libs mpv" to "Alpine Linux"
            }
            osInfo.contains("ID=void") -> {
                "sudo xbps-install -S mpv mpv-devel" to "Void Linux"
            }
            osInfo.contains("ID=gentoo") -> {
                "sudo emerge --ask media-video/mpv" to "Gentoo"
            }
            else -> {
                "sudo apt install libmpv-dev mpv # или аналог в вашем дистрибутиве" to "Linux"
            }
        }

        return MpvInstallGuide(
            isInstalled = isInstalled,
            isLibMpvAvailable = libAvailable,
            isBinaryAvailable = binAvailable,
            osName = name,
            installCommand = cmd,
            manualInstructions = "Для встроенного видеоплеера приложения необходима системная библиотека libmpv (входит в пакет mpv).",
        )
    }

    private fun createMacGuide(
        isInstalled: Boolean,
        libAvailable: Boolean,
        binAvailable: Boolean,
    ): MpvInstallGuide =
        MpvInstallGuide(
            isInstalled = isInstalled,
            isLibMpvAvailable = libAvailable,
            isBinaryAvailable = binAvailable,
            osName = "macOS",
            installCommand = "brew install mpv",
            manualInstructions = "Установите Homebrew и выполните команду 'brew install mpv' в Терминале.",
        )

    private fun createWindowsGuide(
        isInstalled: Boolean,
        libAvailable: Boolean,
        binAvailable: Boolean,
    ): MpvInstallGuide =
        MpvInstallGuide(
            isInstalled = isInstalled,
            isLibMpvAvailable = libAvailable,
            isBinaryAvailable = binAvailable,
            osName = "Windows",
            installCommand = "winget install mpv.net # или choco install mpv",
            manualInstructions = "Скачайте MPV / libmpv и добавьте в системный PATH или установите через winget / scoop / chocolatey.",
        )

    private fun createGenericGuide(
        isInstalled: Boolean,
        libAvailable: Boolean,
        binAvailable: Boolean,
    ): MpvInstallGuide =
        MpvInstallGuide(
            isInstalled = isInstalled,
            isLibMpvAvailable = libAvailable,
            isBinaryAvailable = binAvailable,
            osName = "Неизвестная ОС",
            installCommand = "mpv",
            manualInstructions = "Установите mpv и libmpv для вашей операционной системы.",
        )
}
