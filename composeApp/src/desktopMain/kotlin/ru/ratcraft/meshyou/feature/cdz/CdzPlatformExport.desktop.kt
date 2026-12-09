package ru.ratcraft.meshyou.feature.cdz

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File

internal actual suspend fun platformSaveCdzImagesToGallery(
    images: List<PreparedCdzImage>,
): Int = withContext(Dispatchers.IO) {
    val home = System.getProperty("user.home").orEmpty()
    val dir = File(File(home, "Pictures"), "MeshExpressive").apply { mkdirs() }
    val ts = System.currentTimeMillis()
    var saved = 0
    images.forEachIndexed { idx, img ->
        runCatching {
            val out = File(dir, "cdz_${ts}_${idx + 1}_${img.fileName}")
            out.writeBytes(img.bytes)
            saved++
        }
    }
    saved
}

internal actual suspend fun platformCopyCdzImagesAndTextToClipboard(
    formattedText: String,
    images: List<PreparedCdzImage>,
) {
    platformCopyCdzPlainText(formattedText)
}

internal actual fun platformCopyCdzPlainText(text: String) {
    runCatching {
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        clipboard.setContents(StringSelection(text), null)
    }
}
