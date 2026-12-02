package com.pilldev.zenith.data.sync

import okio.Buffer
import okio.GzipSink
import okio.GzipSource
import okio.buffer

public object GzipCompression {
    public fun compress(data: ByteArray): ByteArray {
        val buffer = Buffer()
        GzipSink(buffer).buffer().use { sink ->
            sink.write(data)
        }
        return buffer.readByteArray()
    }

    public fun decompress(
        compressedData: ByteArray,
        maxOutputBytes: Long,
    ): ByteArray {
        val sourceBuffer = Buffer().apply { write(compressedData) }
        val outputBuffer = Buffer()
        GzipSource(sourceBuffer).buffer().use { gzip ->
            var totalBytes = 0L
            val chunk = Buffer()
            while (true) {
                val read = gzip.read(chunk, 8192L)
                if (read == -1L) break
                totalBytes += read
                require(totalBytes <= maxOutputBytes) {
                    "Decompressed data exceeds the $maxOutputBytes-byte limit"
                }
                outputBuffer.write(chunk, read)
            }
        }
        return outputBuffer.readByteArray()
    }
}
