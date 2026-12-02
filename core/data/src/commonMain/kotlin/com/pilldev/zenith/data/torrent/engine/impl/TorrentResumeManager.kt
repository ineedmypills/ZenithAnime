package com.pilldev.zenith.data.torrent.engine.impl

import co.touchlab.kermit.Logger
import com.frostwire.jlibtorrent.AddTorrentParams
import com.frostwire.jlibtorrent.SessionManager
import com.frostwire.jlibtorrent.TorrentHandle
import com.frostwire.jlibtorrent.Vectors
import com.frostwire.jlibtorrent.alerts.SaveResumeDataAlert
import com.frostwire.jlibtorrent.swig.error_code
import com.frostwire.jlibtorrent.swig.libtorrent
import okio.Path

private const val LOG_TAG = "TorrentResumeManager"

internal object TorrentResumeManager {
    private val BTIH_REGEX = Regex("""xt=urn:btih:([a-zA-Z0-9]+)""", RegexOption.IGNORE_CASE)

    fun extractInfoHash(uri: String): String? {
        val match = BTIH_REGEX.find(uri)
        return match?.groupValues?.getOrNull(1)?.lowercase()
    }

    fun restoreTorrentHandle(
        magnetUri: String,
        saveDir: Path,
        session: SessionManager,
        resumeData: ByteArray?,
    ): TorrentHandle? {
        if (resumeData == null || resumeData.isEmpty()) return null

        return runCatching {
            val ec = error_code()
            val byteVector = Vectors.bytes2byte_vector(resumeData)
            val params = libtorrent.read_resume_data_ex(byteVector, ec)
            if (ec.value() == 0 && params != null) {
                params.save_path = saveDir.toString()
                val swigHandle = session.swig().add_torrent(params, ec)
                if (swigHandle != null && swigHandle.is_valid) {
                    val handle = TorrentHandle(swigHandle)
                    Logger.withTag(LOG_TAG).i { "Restored torrent from resume data: ${handle.name()}" }
                    return handle
                }
            }
            null
        }.onFailure { e ->
            Logger.withTag(LOG_TAG).w(e) { "Failed to restore torrent from resume data, falling back" }
        }.getOrNull()
    }

    fun extractResumeData(alert: SaveResumeDataAlert): ByteArray? =
        runCatching {
            val params = alert.params() ?: return null
            val entry = AddTorrentParams.writeResumeData(params)
            entry.bencode()
        }.onFailure { e ->
            Logger.withTag(LOG_TAG).w(e) { "Failed to extract resume data from alert" }
        }.getOrNull()
}
