package ru.ratcraft.meshyou.plugin

import java.io.File

actual fun pluginRootDir(): String {
    val context = ru.ratcraft.meshyou.data.remote.AndroidPlatformHolder.appContext
        ?: throw IllegalStateException("Android Context не инициализирован")
    return File(context.filesDir, "plugins").absolutePath
}

actual fun joinPath(base: String, name: String): String = File(base, name).path

actual fun fsEnsureDir(path: String): Boolean = File(path).let { it.exists() || it.mkdirs() }

actual fun fsExists(path: String): Boolean = File(path).exists()

actual fun fsIsDirectory(path: String): Boolean = File(path).isDirectory

actual fun fsReadText(path: String): String? = runCatching {
    val file = File(path)
    if (!file.isFile) return null
    file.readText()
}.getOrNull()

actual fun fsWriteText(path: String, text: String): Boolean = runCatching {
    val file = File(path)
    file.parentFile?.mkdirs()
    file.writeText(text)
    true
}.getOrDefault(false)

actual fun fsList(path: String): List<String> =
    File(path).listFiles()?.map { it.name }?.sorted().orEmpty()

actual fun fsDelete(path: String): Boolean = runCatching {
    File(path).deleteRecursively()
}.getOrDefault(false)

actual fun fsCopyFile(sourcePath: String, destinationPath: String): Boolean = runCatching {
    val target = File(destinationPath)
    target.parentFile?.mkdirs()
    File(sourcePath).copyTo(target, overwrite = true)
    true
}.getOrDefault(false)

actual fun fsFileSize(path: String): Long = File(path).length()

actual fun fsReadBytes(path: String): ByteArray? = runCatching { File(path).readBytes() }.getOrNull()

actual fun pickPluginArchive(): String? = null

actual fun fsWriteBytes(path: String, bytes: ByteArray): Boolean = runCatching {
    val file = java.io.File(path)
    file.parentFile?.mkdirs()
    file.writeBytes(bytes)
    true
}.getOrDefault(false)

actual fun inflateRaw(data: ByteArray): ByteArray? {
    if (data.isEmpty()) return ByteArray(0)
    return try {
        val inflater = java.util.zip.Inflater(true)
        try {
            inflater.setInput(data)
            val output = java.io.ByteArrayOutputStream(data.size * 2)
            val buffer = ByteArray(64 * 1024)
            while (!inflater.finished()) {
                val read = inflater.inflate(buffer)
                if (read == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) return null
                } else {
                    output.write(buffer, 0, read)
                }
            }
            output.toByteArray()
        } finally {
            inflater.end()
        }
    } catch (_: Exception) {
        null
    }
}