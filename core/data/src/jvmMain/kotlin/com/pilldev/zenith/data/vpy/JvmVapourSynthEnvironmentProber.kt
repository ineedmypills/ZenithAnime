package com.pilldev.zenith.data.vpy

import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.VapourSynthEnvironmentProber
import com.pilldev.zenith.domain.model.VapourSynthStatus
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

public class JvmVapourSynthEnvironmentProber(
    private val appDispatchers: AppDispatchers,
) : VapourSynthEnvironmentProber {
    override suspend fun probe(customPluginsPath: String?): VapourSynthStatus =
        withContext(appDispatchers.io) {
            val pyScript =
                buildString {
                    appendLine("import os, sys, vapoursynth as vs")
                    appendLine("c = vs.core")
                    if (!customPluginsPath.isNullOrBlank()) {
                        val safePath = customPluginsPath.replace("\\", "/").replace("\"", "\\\"")
                        appendLine("_p = \"$safePath\"")
                        appendLine("try:")
                        appendLine("    if os.path.isdir(_p):")
                        appendLine("        for _f in sorted(os.listdir(_p)):")
                        appendLine("            if _f.endswith(('.so', '.dll', '.dylib')):")
                        appendLine("                try:")
                        appendLine("                    c.std.LoadPlugin(os.path.join(_p, _f))")
                        appendLine("                except Exception:")
                        appendLine("                    pass")
                        appendLine("    elif os.path.isfile(_p):")
                        appendLine("        c.std.LoadPlugin(_p)")
                        appendLine("except Exception:")
                        appendLine("    pass")
                    }
                    appendLine("sys.stdout.write('VS_OK\\n')")
                    appendLine("sys.stdout.write('RIFE:' + str(hasattr(c, 'rife')) + '\\n')")
                    appendLine("sys.stdout.write('MV:' + str(hasattr(c, 'mv')) + '\\n')")
                }

            var lastFailureMessage = "Python executable not found in PATH"
            for (executable in PYTHON_EXECUTABLES) {
                try {
                    val process =
                        ProcessBuilder(executable, "-c", pyScript)
                            .redirectErrorStream(true)
                            .start()

                    val completed = process.waitFor(5, TimeUnit.SECONDS)
                    if (!completed) {
                        process.destroyForcibly()
                        return@withContext VapourSynthStatus(
                            isVapourSynthInstalled = false,
                            isRifePluginFound = false,
                            isMvToolsFound = false,
                            diagnosticMessage = "VapourSynth probe timed out after 5 seconds",
                        )
                    }

                    val output =
                        BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                            reader.readText()
                        }

                    val isVsOk = output.contains("VS_OK")
                    val isRifeOk = output.contains("RIFE:True")
                    val isMvOk = output.contains("MV:True")
                    if (isVsOk) {
                        return@withContext VapourSynthStatus(
                            isVapourSynthInstalled = true,
                            isRifePluginFound = isRifeOk,
                            isMvToolsFound = isMvOk,
                            diagnosticMessage = "VapourSynth ready (RIFE: $isRifeOk, MVTools: $isMvOk)",
                        )
                    }
                    if (output.isNotBlank()) {
                        lastFailureMessage = output.trim().take(200)
                    }
                } catch (e: Exception) {
                    lastFailureMessage = e.message ?: lastFailureMessage
                }
            }

            Logger.withTag("VapourSynthProber").w { "VapourSynth unavailable: $lastFailureMessage" }
            VapourSynthStatus(
                isVapourSynthInstalled = false,
                isRifePluginFound = false,
                isMvToolsFound = false,
                diagnosticMessage = lastFailureMessage,
            )
        }

    private companion object {
        val PYTHON_EXECUTABLES = listOf("python3", "python", "py")
    }
}
