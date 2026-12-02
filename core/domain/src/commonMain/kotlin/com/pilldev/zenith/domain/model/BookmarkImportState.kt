package com.pilldev.zenith.domain.model

public data class BookmarkImportState(
    val status: Status = Status.IDLE,
    val progress: Float = 0f,
    val current: Int = 0,
    val total: Int = 0,
    val currentAnimeName: String = "",
    val fileName: String? = null,
    val sourceName: String? = null,
    val fileBytes: ByteArray? = null,
    val fileExtension: String? = null,
    val report: BookmarkImportReport? = null,
    val error: String? = null,
) {
    public enum class Status {
        IDLE,
        IMPORTING,
        COMPLETED,
        ERROR,
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as BookmarkImportState

        if (status != other.status) return false
        if (progress != other.progress) return false
        if (current != other.current) return false
        if (total != other.total) return false
        if (currentAnimeName != other.currentAnimeName) return false
        if (fileName != other.fileName) return false
        if (sourceName != other.sourceName) return false
        if (fileExtension != other.fileExtension) return false
        if (report != other.report) return false
        if (error != other.error) return false
        if (fileBytes != null) {
            if (other.fileBytes == null) return false
            if (!fileBytes.contentEquals(other.fileBytes)) return false
        } else if (other.fileBytes != null) {
            return false
        }

        return true
    }

    override fun hashCode(): Int {
        var result = status.hashCode()
        result = 31 * result + progress.hashCode()
        result = 31 * result + current
        result = 31 * result + total
        result = 31 * result + currentAnimeName.hashCode()
        result = 31 * result + (fileName?.hashCode() ?: 0)
        result = 31 * result + (sourceName?.hashCode() ?: 0)
        result = 31 * result + (fileBytes?.contentHashCode() ?: 0)
        result = 31 * result + (fileExtension?.hashCode() ?: 0)
        result = 31 * result + (report?.hashCode() ?: 0)
        result = 31 * result + (error?.hashCode() ?: 0)
        return result
    }
}
