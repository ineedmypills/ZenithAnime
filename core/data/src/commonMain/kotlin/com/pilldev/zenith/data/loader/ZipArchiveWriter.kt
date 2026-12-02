package com.pilldev.zenith.data.loader

import okio.Buffer

public class ZipArchiveWriter {
    private val entries = mutableMapOf<String, ByteArray>()

    public fun putEntry(
        name: String,
        data: ByteArray,
    ) {
        entries[name] = data
    }

    public fun toByteArray(): ByteArray {
        val buffer = Buffer()
        val entryMeta = mutableListOf<EntryMetadata>()

        for ((name, data) in entries) {
            val nameBytes = name.encodeToByteArray()
            val crc = Crc32.compute(data)
            val offset = buffer.size

            // Local File Header
            buffer.writeIntLe(0x04034b50) // Local file header signature
            buffer.writeShortLe(20) // Version needed to extract (2.0)
            buffer.writeShortLe(0x0800) // General purpose bit flag (UTF-8)
            buffer.writeShortLe(0) // Compression method: 0 (STORED)
            buffer.writeShortLe(0) // Last mod time
            buffer.writeShortLe(0x0021) // Last mod date (1980-01-01)
            buffer.writeIntLe(crc)
            buffer.writeIntLe(data.size) // Compressed size
            buffer.writeIntLe(data.size) // Uncompressed size
            buffer.writeShortLe(nameBytes.size)
            buffer.writeShortLe(0) // Extra field length
            buffer.write(nameBytes)
            buffer.write(data)

            entryMeta.add(EntryMetadata(nameBytes, crc, data.size, offset))
        }

        val centralDirOffset = buffer.size
        for (meta in entryMeta) {
            // Central Directory File Header
            buffer.writeIntLe(0x02014b50) // Central directory header signature
            buffer.writeShortLe(20) // Version made by
            buffer.writeShortLe(20) // Version needed to extract
            buffer.writeShortLe(0x0800) // General purpose bit flag (UTF-8)
            buffer.writeShortLe(0) // Compression method: 0 (STORED)
            buffer.writeShortLe(0) // Last mod time
            buffer.writeShortLe(0x0021) // Last mod date (1980-01-01)
            buffer.writeIntLe(meta.crc)
            buffer.writeIntLe(meta.size) // Compressed size
            buffer.writeIntLe(meta.size) // Uncompressed size
            buffer.writeShortLe(meta.nameBytes.size)
            buffer.writeShortLe(0) // Extra field length
            buffer.writeShortLe(0) // File comment length
            buffer.writeShortLe(0) // Disk number start
            buffer.writeShortLe(0) // Internal file attributes
            buffer.writeIntLe(0) // External file attributes
            buffer.writeIntLe(meta.offset.toInt()) // Relative offset of local header
            buffer.write(meta.nameBytes)
        }

        val centralDirSize = buffer.size - centralDirOffset

        // End of Central Directory (EOCD)
        buffer.writeIntLe(0x06054b50) // EOCD signature
        buffer.writeShortLe(0) // Number of this disk
        buffer.writeShortLe(0) // Disk where central directory starts
        buffer.writeShortLe(entryMeta.size) // Number of central dir records on this disk
        buffer.writeShortLe(entryMeta.size) // Total number of central dir records
        buffer.writeIntLe(centralDirSize.toInt())
        buffer.writeIntLe(centralDirOffset.toInt())
        buffer.writeShortLe(0) // Comment length

        return buffer.readByteArray()
    }

    private data class EntryMetadata(
        val nameBytes: ByteArray,
        val crc: Int,
        val size: Int,
        val offset: Long,
    )

    private object Crc32 {
        private val table = IntArray(256) { i ->
            var c = i
            for (k in 0 until 8) {
                c = if ((c and 1) != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1
            }
            c
        }

        fun compute(bytes: ByteArray): Int {
            var crc = 0xFFFFFFFF.toInt()
            for (b in bytes) {
                val index = (crc xor b.toInt()) and 0xFF
                crc = (crc ushr 8) xor table[index]
            }
            return crc xor 0xFFFFFFFF.toInt()
        }
    }
}
