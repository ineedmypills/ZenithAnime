package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.downloadsDir
import com.pilldev.zenith.domain.repository.ReportExportRepository
import me.tatarka.inject.annotations.Inject
import okio.FileSystem

@Inject
public class DefaultReportExportRepositoryImpl(
    private val context: PlatformContext,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
) : ReportExportRepository {
    override suspend fun exportReport(
        fileName: String,
        content: String,
        mimeType: String,
    ): String? =
        try {
            val targetDir = context.downloadsDir
            fileSystem.createDirectories(targetDir)
            val targetFile = targetDir / fileName
            fileSystem.write(targetFile) {
                writeUtf8(content)
            }
            targetFile.toString()
        } catch (e: Exception) {
            co.touchlab.kermit.Logger
                .withTag("ReportExporter")
                .e(e) { "Failed exporting report to file" }
            null
        }
}
