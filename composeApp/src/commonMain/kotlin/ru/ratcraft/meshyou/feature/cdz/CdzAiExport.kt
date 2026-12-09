package ru.ratcraft.meshyou.feature.cdz

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import ru.ratcraft.meshyou.data.repository.CdzSolveClient

internal enum class CdzImageDestination {
    GALLERY_AND_TEXT,
    CLIPBOARD_HISTORY,
    TEXT_ONLY,
}

internal data class CdzAiPreparedState(
    val extracted: CdzExtractedExport,
    val preparedImages: List<PreparedCdzImage>,
    val failedLinks: List<String>,
) {
    val totalFoundImages: Int get() = extracted.imagesArray.size
}

/** Скачивает и подготавливает все изображения из текущего набора заданий ЦДЗ. */
internal suspend fun prepareNativeCdzAiAssets(
    pageUrl: String,
    tasks: List<CdzTask>,
): CdzAiPreparedState {
    val extracted = collectCdzImages(tasks)
    if (extracted.imagesArray.isEmpty()) {
        return CdzAiPreparedState(
            extracted = extracted,
            preparedImages = emptyList(),
            failedLinks = emptyList(),
        )
    }
    val referer = pageUrl.ifBlank { CdzSolveClient.BASE }
    val result = withContext(Dispatchers.IO) {
        prepareCdzImagesKmp(extracted.imagesArray, referer)
    }
    return CdzAiPreparedState(
        extracted = extracted,
        preparedImages = result.prepared,
        failedLinks = result.failedLinks.map { (tag, url) ->
            if (tag.isNotBlank()) "$tag — $url" else url
        },
    )
}

/**
 * Копирует промпт выбранного режима в буфер и при наличии изображений сохраняет
 * их согласно выбранному пользователем способу. Возвращает краткий текст статуса.
 */
internal suspend fun performCdzAiExport(
    title: String,
    tasks: List<CdzTask>,
    mode: CdzPromptMode,
    assets: CdzAiPreparedState?,
    destination: CdzImageDestination,
): String {
    val extracted = assets?.extracted ?: collectCdzImages(tasks)
    val prepared = assets?.preparedImages.orEmpty()
    val failed = assets?.failedLinks.orEmpty()

    val promptText = buildCdzPromptText(
        title = title,
        tasks = tasks,
        mode = mode,
        copiedImagesCount = if (destination == CdzImageDestination.TEXT_ONLY) 0 else prepared.size,
        failedImageLinks = if (destination == CdzImageDestination.TEXT_ONLY) {
            (0 until extracted.imagesArray.size).mapNotNull { idx ->
                val obj = extracted.imagesArray.optJSONObject(idx) ?: return@mapNotNull null
                val tag = obj.optString("tag")
                val url = obj.optString("url")
                if (url.isBlank()) null else "$tag — $url"
            }
        } else {
            failed
        },
        imageTagsByTask = extracted.imageTagsByTask,
    )

    val modeLabel = if (mode == CdzPromptMode.SCRIPT) "Промпт со скриптом" else "Обычный промпт"

    return when {
        prepared.isEmpty() || destination == CdzImageDestination.TEXT_ONLY -> {
            withContext(Dispatchers.Main) {
                platformCopyCdzPlainText(promptText)
            }
            if (failed.isNotEmpty() && destination != CdzImageDestination.TEXT_ONLY) {
                "$modeLabel скопирован (фото не скачались: ${failed.size}, ссылки в тексте)"
            } else {
                "$modeLabel скопирован (${tasks.size} зад.)"
            }
        }
        destination == CdzImageDestination.GALLERY_AND_TEXT -> {
            val savedCount = withContext(Dispatchers.IO) {
                platformSaveCdzImagesToGallery(prepared)
            }
            withContext(Dispatchers.Main) {
                platformCopyCdzPlainText(promptText)
            }
            if (savedCount > 0) {
                "$modeLabel в буфере, в галерее фото: $savedCount"
            } else {
                "$modeLabel скопирован (не удалось сохранить фото в галерею)"
            }
        }
        destination == CdzImageDestination.CLIPBOARD_HISTORY -> {
            withContext(Dispatchers.Main) {
                platformCopyCdzImagesAndTextToClipboard(
                    formattedText = promptText,
                    images = prepared,
                )
            }
            "$modeLabel и фото (${prepared.size} шт.) отправлены в буфер"
        }
        else -> {
            withContext(Dispatchers.Main) {
                platformCopyCdzPlainText(promptText)
            }
            "$modeLabel скопирован"
        }
    }
}
