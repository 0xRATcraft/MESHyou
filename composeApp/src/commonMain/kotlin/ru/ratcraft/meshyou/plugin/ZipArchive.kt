package ru.ratcraft.meshyou.plugin

/**
 * Минимальный читатель ZIP: центральный каталог, локальные заголовки и
 * распаковка методами stored/deflate. Общий код для всех платформ, поэтому
 * iOS не требует сторонних архиваторов.
 */
data class ZipEntryHeader(
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val method: Int,
    val compressedSize: Int,
    val localHeaderOffset: Int
)

private const val EOCD_SIGNATURE = 0x06054b50
private const val CENTRAL_SIGNATURE = 0x02014b50
private const val LOCAL_SIGNATURE = 0x04034b50

private fun ByteArray.u16(offset: Int): Int =
    (this[offset].toInt() and 0xFF) or ((this[offset + 1].toInt() and 0xFF) shl 8)

private fun ByteArray.u32(offset: Int): Int =
    (this[offset].toInt() and 0xFF) or
        ((this[offset + 1].toInt() and 0xFF) shl 8) or
        ((this[offset + 2].toInt() and 0xFF) shl 16) or
        ((this[offset + 3].toInt() and 0xFF) shl 24)

/** Разбирает центральный каталог архива. Пустой список — архив не ZIP. */
fun parseZipDirectory(bytes: ByteArray): List<ZipEntryHeader> {
    if (bytes.size < 22) return emptyList()

    var eocd = -1
    var index = bytes.size - 22
    val minIndex = maxOf(0, bytes.size - 22 - 0xFFFF)
    while (index >= minIndex) {
        if (bytes.u32(index) == EOCD_SIGNATURE) {
            eocd = index
            break
        }
        index--
    }
    if (eocd < 0) return emptyList()

    val entryCount = bytes.u16(eocd + 10)
    val centralOffset = bytes.u32(eocd + 16)
    if (centralOffset <= 0 || centralOffset >= bytes.size) return emptyList()

    val result = ArrayList<ZipEntryHeader>(entryCount)
    var cursor = centralOffset
    repeat(entryCount) {
        if (cursor + 46 > bytes.size) return@repeat
        if (bytes.u32(cursor) != CENTRAL_SIGNATURE) return@repeat
        val method = bytes.u16(cursor + 10)
        val compressedSize = bytes.u32(cursor + 20)
        val uncompressedSize = bytes.u32(cursor + 24)
        val nameLength = bytes.u16(cursor + 28)
        val extraLength = bytes.u16(cursor + 30)
        val commentLength = bytes.u16(cursor + 32)
        val localOffset = bytes.u32(cursor + 42)
        if (cursor + 46 + nameLength > bytes.size) return@repeat
        val name = bytes.copyOfRange(cursor + 46, cursor + 46 + nameLength).decodeToString()
        result += ZipEntryHeader(
            name = name,
            isDirectory = name.endsWith("/"),
            size = uncompressedSize.toLong() and 0xFFFFFFFFL,
            method = method,
            compressedSize = compressedSize,
            localHeaderOffset = localOffset
        )
        cursor += 46 + nameLength + extraLength + commentLength
    }
    return result
}

/** Достаёт содержимое записи из уже прочитанного архива. */
fun readZipEntry(bytes: ByteArray, entry: ZipEntryHeader): ByteArray? {
    val offset = entry.localHeaderOffset
    if (offset < 0 || offset + 30 > bytes.size) return null
    if (bytes.u32(offset) != LOCAL_SIGNATURE) return null
    val nameLength = bytes.u16(offset + 26)
    val extraLength = bytes.u16(offset + 28)
    val dataStart = offset + 30 + nameLength + extraLength
    val dataEnd = dataStart + entry.compressedSize
    if (dataStart < 0 || dataEnd > bytes.size || dataEnd < dataStart) return null
    val raw = bytes.copyOfRange(dataStart, dataEnd)
    return when (entry.method) {
        0 -> raw
        8 -> inflateRaw(raw)
        else -> null
    }
}

/** Распаковка raw DEFLATE (без zlib-заголовка). */
expect fun inflateRaw(data: ByteArray): ByteArray?
