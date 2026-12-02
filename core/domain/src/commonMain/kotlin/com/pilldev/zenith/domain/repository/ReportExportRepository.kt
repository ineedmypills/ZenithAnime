package com.pilldev.zenith.domain.repository

public interface ReportExportRepository {
    /**
     * Exports text report content into a file in user-accessible storage (Downloads / Documents / App files).
     * @param fileName desired file name with extension (e.g. "zenith-diagnostic-1787438117.md")
     * @param content text content of the report
     * @param mimeType MIME type of the file
     * @return Absolute file path or URI of the exported file, or null if export failed.
     */
    public suspend fun exportReport(
        fileName: String,
        content: String,
        mimeType: String = "text/markdown",
    ): String?
}
