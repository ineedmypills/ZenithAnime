package com.pilldev.zenith.ui.file

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.io.FilenameFilter

@Composable
public actual fun rememberFilePicker(
    mimeType: String,
    title: String?,
    onFilePicked: (FilePickerResult) -> Unit,
): () -> Unit =
    remember(title, mimeType) {
        {
            val dialog = FileDialog(null as Frame?, title ?: "Select File", FileDialog.LOAD)
            dialog.isVisible = true
            val filename = dialog.file
            val dir = dialog.directory
            if (filename != null && dir != null) {
                val file = File(dir, filename)
                if (file.exists() && file.isFile) {
                    val bytes = file.readBytes()
                    val extension = filename.substringAfterLast('.', "").lowercase()
                    onFilePicked(FilePickerResult(bytes, filename, extension))
                }
            }
        }
    }

private val MEDIA_EXTENSIONS: Set<String> =
    setOf("mp4", "mkv", "avi", "webm", "mov", "m4v", "flv", "ts", "m3u8", "mp3", "flac", "ogg", "wav", "opus", "aac", "torrent")

@Composable
public actual fun rememberMediaFilePicker(
    title: String?,
    onMediaPicked: (MediaFileResult) -> Unit,
): () -> Unit =
    remember(title) {
        {
            val dialog = FileDialog(null as Frame?, title ?: "Open Media File", FileDialog.LOAD)
            dialog.filenameFilter =
                FilenameFilter { _, name ->
                    val ext = name.substringAfterLast('.', "").lowercase()
                    ext in MEDIA_EXTENSIONS
                }
            dialog.isVisible = true
            val filename = dialog.file
            val dir = dialog.directory
            if (filename != null && dir != null) {
                val file = File(dir, filename)
                if (file.exists() && file.isFile) {
                    onMediaPicked(MediaFileResult(uriOrPath = file.absolutePath, fileName = filename))
                }
            }
        }
    }
