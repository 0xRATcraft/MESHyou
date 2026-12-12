@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package ru.ratcraft.meshyou.plugin

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.fwrite
import platform.posix.memset
import platform.zlib.ZLIB_VERSION
import platform.zlib.Z_BUF_ERROR
import platform.zlib.Z_NO_FLUSH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit2_
import platform.zlib.z_stream_s

@OptIn(ExperimentalForeignApi::class)
actual fun pluginRootDir(): String {
    val base = NSSearchPathForDirectoriesInDomains(
        NSApplicationSupportDirectory,
        NSUserDomainMask,
        true
    ).firstOrNull() as? String ?: "."
    return "$base/MESHyou/plugins"
}

actual fun joinPath(base: String, name: String): String =
    if (base.endsWith("/")) "$base$name" else "$base/$name"

actual fun fsEnsureDir(path: String): Boolean =
    NSFileManager.defaultManager.createDirectoryAtPath(
        path = path,
        withIntermediateDirectories = true,
        attributes = null,
        error = null
    ) || NSFileManager.defaultManager.fileExistsAtPath(path)

actual fun fsExists(path: String): Boolean =
    NSFileManager.defaultManager.fileExistsAtPath(path)

actual fun fsIsDirectory(path: String): Boolean {
    val attrs = NSFileManager.defaultManager.attributesOfItemAtPath(path, null)
    return (attrs?.get("NSFileType") as? String) == "NSFileTypeDirectory"
}

@OptIn(ExperimentalForeignApi::class)
actual fun fsReadText(path: String): String? {
    val file = fopen(path, "rb") ?: return null
    return try {
        val buffer = ByteArray(64 * 1024)
        val builder = StringBuilder()
        while (true) {
            val read = buffer.usePinned { pinned ->
                fread(pinned.addressOf(0), 1.convert(), buffer.size.convert(), file).toInt()
            }
            if (read <= 0) break
            builder.append(buffer.decodeToString(0, read))
        }
        builder.toString()
    } finally {
        fclose(file)
    }
}

@OptIn(ExperimentalForeignApi::class)
actual fun fsWriteText(path: String, text: String): Boolean {
    val parent = path.substringBeforeLast('/', "")
    if (parent.isNotEmpty()) fsEnsureDir(parent)
    val file = fopen(path, "wb") ?: return false
    return try {
        val bytes = text.encodeToByteArray()
        val written = bytes.usePinned { pinned ->
            fwrite(pinned.addressOf(0), 1.convert(), bytes.size.convert(), file)
        }
        written.toLong() == bytes.size.toLong()
    } finally {
        fclose(file)
    }
}

actual fun fsList(path: String): List<String> =
    (NSFileManager.defaultManager.contentsOfDirectoryAtPath(path, null) as? List<*>)
        ?.filterIsInstance<String>()
        ?.sorted()
        .orEmpty()

actual fun fsDelete(path: String): Boolean =
    NSFileManager.defaultManager.removeItemAtPath(path, null)

actual fun fsCopyFile(sourcePath: String, destinationPath: String): Boolean =
    NSFileManager.defaultManager.copyItemAtPath(sourcePath, destinationPath, null)

actual fun fsFileSize(path: String): Long {
    val attrs = NSFileManager.defaultManager.attributesOfItemAtPath(path, null)
    val size = attrs?.get("NSFileSize")
    return (size as? Number)?.toLong() ?: 0L
}

actual fun fsReadBytes(path: String): ByteArray? {
    val file = fopen(path, "rb") ?: return null
    return try {
        val chunks = mutableListOf<ByteArray>()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = buffer.usePinned { pinned ->
                fread(pinned.addressOf(0), 1.convert(), buffer.size.convert(), file).toInt()
            }
            if (read <= 0) break
            chunks += buffer.copyOf(read)
        }
        chunks.fold(ByteArray(0)) { acc, part -> acc + part }
    } finally {
        fclose(file)
    }
}

actual fun pickPluginArchive(): String? = null

@OptIn(ExperimentalForeignApi::class)
actual fun fsWriteBytes(path: String, bytes: ByteArray): Boolean {
    val parent = path.substringBeforeLast('/', "")
    if (parent.isNotEmpty()) fsEnsureDir(parent)
    val file = fopen(path, "wb") ?: return false
    return try {
        if (bytes.isEmpty()) return true
        val written = bytes.usePinned { pinned ->
            fwrite(pinned.addressOf(0), 1.convert(), bytes.size.convert(), file)
        }
        written.toLong() == bytes.size.toLong()
    } finally {
        fclose(file)
    }
}

/** Распаковка raw DEFLATE через zlib (доступен в Kotlin/Native на Apple). */
@OptIn(ExperimentalForeignApi::class)
actual fun inflateRaw(data: ByteArray): ByteArray? {
    if (data.isEmpty()) return ByteArray(0)
    return try {
        memScoped {
            val stream = alloc<z_stream_s>()
            stream.zalloc = null
            stream.zfree = null
            stream.opaque = null
            if (inflateInit2_(stream.ptr, -15, ZLIB_VERSION, sizeOf<z_stream_s>().convert()) != Z_OK) {
                return@memScoped null
            }
            try {
                val output = mutableListOf<ByteArray>()
                val buffer = ByteArray(64 * 1024)
                data.usePinned { inputPinned ->
                    stream.next_in = inputPinned.addressOf(0).reinterpret()
                    stream.avail_in = data.size.convert()
                    buffer.usePinned { outputPinned ->
                        while (true) {
                            stream.next_out = outputPinned.addressOf(0).reinterpret()
                            stream.avail_out = buffer.size.convert()
                            val code = inflate(stream.ptr, Z_NO_FLUSH)
                            val produced = buffer.size - stream.avail_out.toInt()
                            if (produced > 0) output += buffer.copyOf(produced)
                            if (code == Z_STREAM_END) break
                            if (code != Z_OK && code != Z_BUF_ERROR) return@memScoped null
                            if (code == Z_BUF_ERROR && produced == 0) break
                        }
                    }
                }
                output.fold(ByteArray(0)) { acc, part -> acc + part }
            } finally {
                inflateEnd(stream.ptr)
            }
        }
    } catch (_: Throwable) {
        null
    }
}