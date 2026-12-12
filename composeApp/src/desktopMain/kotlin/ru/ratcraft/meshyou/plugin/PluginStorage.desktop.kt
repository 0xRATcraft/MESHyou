package ru.ratcraft.meshyou.plugin

import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

private fun appDataRoot(): File {
    val os = System.getProperty("os.name").lowercase()
    val home = System.getProperty("user.home")
    return when {
        os.contains("win") -> File(System.getenv("APPDATA") ?: "$home/AppData/Roaming", "MESHyou")
        os.contains("mac") -> File(home, "Library/Application Support/MESHyou")
        else -> File(System.getenv("XDG_DATA_HOME") ?: "$home/.local/share", "MESHyou")
    }
}

actual fun pluginRootDir(): String = File(appDataRoot(), "plugins").absolutePath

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

actual fun pickPluginArchive(): String? = runCatching {
    val chooser = JFileChooser().apply {
        dialogTitle = "Выберите пакет плагина (.myp)"
        fileFilter = FileNameExtensionFilter("Пакет плагина MESHyou (*.myp)", "myp")
        isAcceptAllFileFilterUsed = true
    }
    if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
        chooser.selectedFile?.absolutePath
    } else null
}.getOrNull()
