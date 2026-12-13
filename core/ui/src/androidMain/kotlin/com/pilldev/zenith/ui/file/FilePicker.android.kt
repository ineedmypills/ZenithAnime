package com.pilldev.zenith.ui.file

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
public actual fun rememberFilePicker(
    mimeType: String,
    title: String?,
    onFilePicked: (FilePickerResult) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent(),
        ) { uri: Uri? ->
            uri?.let {
                val bytes =
                    context.contentResolver
                        .openInputStream(it)
                        ?.use { stream -> stream.readBytes() }
                val fileName =
                    context.contentResolver
                        .query(it, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                            } else {
                                null
                            }
                        } ?: it.lastPathSegment ?: "file"
                val extension = fileName.substringAfterLast('.', "").lowercase()
                if (bytes != null) {
                    onFilePicked(FilePickerResult(bytes, fileName, extension))
                }
            }
        }
    return { launcher.launch(mimeType) }
}

@Composable
public actual fun rememberMediaFilePicker(
    title: String?,
    onMediaPicked: (MediaFileResult) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri: Uri? ->
            uri?.let {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        it,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }.let { }
                val fileName =
                    context.contentResolver
                        .query(it, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                            } else {
                                null
                            }
                        } ?: it.lastPathSegment ?: "Media"
                onMediaPicked(MediaFileResult(uriOrPath = it.toString(), fileName = fileName))
            }
        }
    return { launcher.launch(arrayOf("video/*", "audio/*")) }
}
