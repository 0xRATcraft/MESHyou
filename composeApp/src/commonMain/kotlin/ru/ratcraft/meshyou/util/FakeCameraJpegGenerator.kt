package ru.ratcraft.meshyou.util

import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.random.Random

expect fun platformCreateBrokenCameraJpegUri(bytes: ByteArray): String?

/**
 * Generates a realistic broken/truncated camera JPEG file with valid SOI and EXIF APP1 metadata
 * (Make, Model, Software, DateTime) followed by truncated/corrupted image scan data.
 */
object FakeCameraJpegGenerator {

    fun createBrokenCameraJpegUri(): String? {
        return platformCreateBrokenCameraJpegUri(buildBrokenJpegBytes())
    }

    fun buildBrokenJpegBytes(): ByteArray {
        val out = ByteBufferWriter(8192)

        // 1. SOI (Start of Image)
        out.writeByte(0xFF)
        out.writeByte(0xD8)

        // 2. APP1 (EXIF)
        val exifPayload = buildExifPayload()
        val app1Length = exifPayload.size + 2
        out.writeByte(0xFF)
        out.writeByte(0xE1)
        out.writeByte((app1Length ushr 8) and 0xFF)
        out.writeByte(app1Length and 0xFF)
        out.writeBytes(exifPayload)

        // 3. DQT (Define Quantization Table - standard luminance table)
        out.writeBytes(
            byteArrayOf(
                0xFF.toByte(), 0xDB.toByte(), 0x00, 0x43, 0x00,
                16, 11, 10, 16, 24, 40, 51, 61,
                12, 12, 14, 19, 26, 58, 60, 55,
                14, 13, 16, 24, 40, 57, 69, 56,
                14, 17, 22, 29, 51, 87, 80, 62,
                18, 22, 37, 56, 68, 109, 103, 77,
                24, 35, 55, 64, 81, 104, 113, 92,
                49, 64, 78, 87, 103, 121, 120, 101,
                72, 92, 95, 98, 112, 100, 103, 99
            )
        )

        // 4. SOF0 (Baseline DCT) header claiming 4000x3000 3-channel image
        out.writeBytes(
            byteArrayOf(
                0xFF.toByte(), 0xC0.toByte(),
                0x00, 0x11, // length = 17
                0x08,       // 8-bit precision
                0x0B, 0xB8.toByte(), // height = 3000
                0x0F, 0xA0.toByte(), // width = 4000
                0x03,       // 3 components
                0x01, 0x22, 0x00,
                0x02, 0x11, 0x01,
                0x03, 0x11, 0x01
            )
        )

        // 5. SOS (Start of Scan) followed by truncated/corrupted entropy-coded data (no EOI FF D9)
        out.writeBytes(
            byteArrayOf(
                0xFF.toByte(), 0xDA.toByte(),
                0x00, 0x0C, // length = 12
                0x03,
                0x01, 0x00,
                0x02, 0x11,
                0x03, 0x11,
                0x00, 0x3F, 0x00
            )
        )

        // Realistic ~6 KB truncated camera scan payload (avoiding 0xFF 0xD9 EOI marker)
        val corruptedScan = ByteArray(6144) {
            Random.nextInt(0, 250).toByte()
        }
        out.writeBytes(corruptedScan)

        return out.toByteArray()
    }

    private fun formatExifDateTime(): String {
        val dt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val y = dt.year.toString().padStart(4, '0')
        val m = dt.monthNumber.toString().padStart(2, '0')
        val d = dt.dayOfMonth.toString().padStart(2, '0')
        val h = dt.hour.toString().padStart(2, '0')
        val min = dt.minute.toString().padStart(2, '0')
        val s = dt.second.toString().padStart(2, '0')
        return "$y:$m:$d $h:$min:$s"
    }

    private fun buildExifPayload(): ByteArray {
        val dateStr = formatExifDateTime()
        val tags = listOf(
            0x010F to "Google\u0000",
            0x0110 to "Pixel 9a\u0000",
            0x0131 to "HDR+ 1.0.642815932zd\u0000",
            0x0132 to "$dateStr\u0000",
            0x013B to "Google Camera\u0000"
        )

        val ifdStartOffset = 8 // right after TIFF header
        val ifdSize = 2 + tags.size * 12 + 4 // count(2) + entries(12*N) + nextIfdOffset(4)
        var dataOffset = ifdStartOffset + ifdSize

        val tiffBuf = ByteBufferWriter(1024)
        // TIFF Header: "II", 0x002A, IFD0 offset = 8
        tiffBuf.writeByte('I'.code)
        tiffBuf.writeByte('I'.code)
        tiffBuf.writeShortLE(0x002A)
        tiffBuf.writeIntLE(ifdStartOffset)

        // IFD0 entry count
        tiffBuf.writeShortLE(tags.size)

        val stringData = ByteBufferWriter(256)
        for ((tagId, value) in tags) {
            val bytes = value.encodeToByteArray()
            tiffBuf.writeShortLE(tagId)
            tiffBuf.writeShortLE(2) // ASCII type
            tiffBuf.writeIntLE(bytes.size)
            if (bytes.size <= 4) {
                val padded = ByteArray(4)
                bytes.copyInto(padded, endIndex = bytes.size)
                tiffBuf.writeBytes(padded)
            } else {
                tiffBuf.writeIntLE(dataOffset)
                stringData.writeBytes(bytes)
                dataOffset += bytes.size
            }
        }
        // Next IFD offset = 0
        tiffBuf.writeIntLE(0)
        tiffBuf.writeBytes(stringData.toByteArray())

        val exifHeader = "Exif\u0000\u0000".encodeToByteArray()
        return exifHeader + tiffBuf.toByteArray()
    }

    private class ByteBufferWriter(initialCapacity: Int = 256) {
        private var buf = ByteArray(initialCapacity)
        private var size = 0

        private fun ensureCapacity(needed: Int) {
            if (size + needed <= buf.size) return
            var newCap = buf.size * 2
            while (newCap < size + needed) newCap *= 2
            buf = buf.copyOf(newCap)
        }

        fun writeByte(b: Int) {
            ensureCapacity(1)
            buf[size++] = b.toByte()
        }

        fun writeBytes(bytes: ByteArray) {
            ensureCapacity(bytes.size)
            bytes.copyInto(buf, destinationOffset = size)
            size += bytes.size
        }

        fun writeShortLE(v: Int) {
            writeByte(v and 0xFF)
            writeByte((v ushr 8) and 0xFF)
        }

        fun writeIntLE(v: Int) {
            writeByte(v and 0xFF)
            writeByte((v ushr 8) and 0xFF)
            writeByte((v ushr 16) and 0xFF)
            writeByte((v ushr 24) and 0xFF)
        }

        fun toByteArray(): ByteArray = buf.copyOf(size)
    }
}
