package ru.ratcraft.meshyou.feature.cdz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/**
 * Условие задания ЦДЗ: стилизованные текстовые блоки и медиа.
 */
@Composable
fun CdzQuestionContent(
    elements: JsonArray,
    modifier: Modifier = Modifier,
    onDownloadVideo: ((JsonObject) -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (index in 0 until elements.size) {
            val block = elements.optJSONObject(index) ?: continue
            CdzQuestionBlock(block, onDownloadVideo = onDownloadVideo)
        }
    }
}

/** Один блок условия. */
@Composable
internal fun CdzQuestionBlock(
    block: JsonObject,
    modifier: Modifier = Modifier,
    onDownloadVideo: ((JsonObject) -> Unit)? = null,
) {
    val type = block.optString("type")
    if (type == "content/atomic") {
        CdzAtomicMedia(block, modifier, onDownloadVideo)
        return
    }
    if (type.startsWith("content/math") || block.optString("atomic_type") == "math") {
        val math = parseMathContent(
            block.optString("content").ifBlank { block.optString("text") }
        )
        if (math.isNotBlank()) {
            CdzRichText(
                text = math,
                spans = emptyList(),
                modifier = modifier,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        return
    }

    val text = block.optString("text")
    if (text.isNotBlank()) {
        val spans = remember(block) {
            parseTextSpans(text, block.optJSONArray("text_styles"))
        }
        CdzRichText(
            text = text,
            spans = spans,
            modifier = modifier,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }

    val content = block.optJSONArray("content") ?: return
    for (partIndex in 0 until content.size) {
        val part = content.optJSONObject(partIndex) ?: continue
        val partType = part.optString("type")
        if (partType.startsWith("content/math") ||
            part.optString("atomic_type") == "math"
        ) {
            val math = parseMathContent(
                part.optString("content").ifBlank { part.optString("text") }
            )
            if (math.isNotBlank()) {
                CdzRichText(
                    text = math,
                    spans = emptyList(),
                    modifier = modifier,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            continue
        }
        if (cdzAtomicMediaType(part).isNotBlank()) {
            CdzAtomicMedia(part, modifier, onDownloadVideo)
            continue
        }
        if (partType.startsWith("content/text")) {
            val partText = part.optString("text")
            if (partText.isNotBlank()) {
                val spans = remember(part) {
                    parseTextSpans(partText, part.optJSONArray("text_styles"))
                }
                CdzRichText(
                    text = partText,
                    spans = spans,
                    modifier = modifier,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun CdzAtomicMedia(
    block: JsonObject,
    modifier: Modifier = Modifier,
    onDownloadVideo: ((JsonObject) -> Unit)? = null,
) {
    when (cdzAtomicMediaType(block)) {
        "image" -> CdzAtomicImage(block, modifier)
        "video" -> CdzAtomicVideo(block, modifier, onDownloadVideo)
    }
}

@Composable
private fun CdzAtomicVideo(
    block: JsonObject,
    modifier: Modifier = Modifier,
    onDownloadVideo: ((JsonObject) -> Unit)?,
) {
    val title = block.optString("description")
        .ifBlank { block.optString("title") }
        .trim()
        .ifBlank { "Видео" }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (onDownloadVideo != null) {
            FilledTonalButton(
                onClick = { onDownloadVideo(block) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Скачать видео",
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun CdzAtomicImage(block: JsonObject, modifier: Modifier = Modifier) {
    val url = cdzAbsoluteUrl(
        block.optString("relative_url")
            .ifBlank { block.optString("preview_url") }
    )
    CdzRemoteImage(
        url = url,
        description = block.optString("description").trim(),
        modifier = modifier,
    )
}
