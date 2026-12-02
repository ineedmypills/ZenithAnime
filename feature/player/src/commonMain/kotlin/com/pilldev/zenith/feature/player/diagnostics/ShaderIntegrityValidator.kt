package com.pilldev.zenith.feature.player.diagnostics

import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.Path.Companion.toPath

public data class ShaderHeaderInfo(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val lineCount: Int,
    val sha256: String,
    val hooks: List<String>,
    val binds: List<String>,
    val saves: List<String>,
    val descriptions: List<String>,
    val hasHookFunction: Boolean,
    val isSyntaxBalanced: Boolean,
    val hasPrecisionSpecifier: Boolean,
    val isValid: Boolean,
    val errors: List<String>,
)

public object ShaderIntegrityValidator {
    public fun validateShader(
        name: String,
        filePath: String,
        fileSystem: FileSystem = FileSystem.SYSTEM,
    ): ShaderHeaderInfo {
        val path = filePath.toPath()
        if (!fileSystem.exists(path)) {
            return ShaderHeaderInfo(
                name = name,
                path = filePath,
                sizeBytes = 0,
                lineCount = 0,
                sha256 = "N/A",
                hooks = emptyList(),
                binds = emptyList(),
                saves = emptyList(),
                descriptions = emptyList(),
                hasHookFunction = false,
                isSyntaxBalanced = false,
                hasPrecisionSpecifier = false,
                isValid = false,
                errors = listOf("Файл не найден на диске: $filePath"),
            )
        }

        return try {
            val content = fileSystem.read(path) { readUtf8() }
            val lines = content.lines()
            val sizeBytes = content.encodeUtf8().size.toLong()
            val sha256 = content.encodeUtf8().sha256().hex()

            val hooks = mutableListOf<String>()
            val binds = mutableListOf<String>()
            val saves = mutableListOf<String>()
            val descriptions = mutableListOf<String>()
            val errors = mutableListOf<String>()

            var openBraces = 0
            var closeBraces = 0
            var hasHookFunction = false
            var hasPrecision = false

            for (line in lines) {
                val trimmed = line.trim()
                when {
                    trimmed.startsWith("//!HOOK") -> hooks.add(trimmed.removePrefix("//!HOOK").trim())
                    trimmed.startsWith("//!BIND") -> binds.add(trimmed.removePrefix("//!BIND").trim())
                    trimmed.startsWith("//!SAVE") -> saves.add(trimmed.removePrefix("//!SAVE").trim())
                    trimmed.startsWith("//!DESC") -> descriptions.add(trimmed.removePrefix("//!DESC").trim())
                    trimmed.contains("hook(") -> hasHookFunction = true
                    trimmed.contains("precision mediump float;") -> hasPrecision = true
                }
                for (ch in line) {
                    if (ch == '{') openBraces++
                    if (ch == '}') closeBraces++
                }
            }

            val isSyntaxBalanced = openBraces == closeBraces
            if (!isSyntaxBalanced) {
                errors.add("Несбалансированные фигурные скобки: { = $openBraces, } = $closeBraces")
            }
            if (hooks.isEmpty()) {
                errors.add("Отсутствуют директивы //!HOOK в GLSL коде")
            }
            if (!hasHookFunction) {
                errors.add("Отсутствует сигнатура точки входа vec4 hook()")
            }

            val isValid = errors.isEmpty() && sizeBytes > 0

            ShaderHeaderInfo(
                name = name,
                path = filePath,
                sizeBytes = sizeBytes,
                lineCount = lines.size,
                sha256 = sha256,
                hooks = hooks,
                binds = binds,
                saves = saves,
                descriptions = descriptions,
                hasHookFunction = hasHookFunction,
                isSyntaxBalanced = isSyntaxBalanced,
                hasPrecisionSpecifier = hasPrecision,
                isValid = isValid,
                errors = errors,
            )
        } catch (e: Exception) {
            ShaderHeaderInfo(
                name = name,
                path = filePath,
                sizeBytes = 0,
                lineCount = 0,
                sha256 = "ERROR",
                hooks = emptyList(),
                binds = emptyList(),
                saves = emptyList(),
                descriptions = emptyList(),
                hasHookFunction = false,
                isSyntaxBalanced = false,
                hasPrecisionSpecifier = false,
                isValid = false,
                errors = listOf("Ошибка чтения GLSL файла: ${e.message}"),
            )
        }
    }
}
