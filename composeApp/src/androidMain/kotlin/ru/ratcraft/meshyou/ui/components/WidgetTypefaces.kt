package ru.ratcraft.meshyou.ui.components

import android.content.Context
import android.graphics.Typeface

object WidgetTypefaces {
    private val cache = mutableMapOf<String, Typeface>()

    fun typefaceForId(context: Context, fontId: String): Typeface? {
        return cache.getOrPut("id:$fontId") {
            runCatching { resolve(context, fontId) }
                .getOrNull()
                ?: Typeface.DEFAULT
        }
    }

    fun typefaceForFile(context: Context, fontFile: String): Typeface? {
        return cache.getOrPut("file:$fontFile") {
            runCatching { Typeface.createFromAsset(context.assets, fontFile) }
                .getOrNull()
                ?: Typeface.DEFAULT
        }
    }

    private fun resolve(context: Context, fontId: String): Typeface? {
        val resId = context.resources.getIdentifier(fontId, "font", context.packageName)
        if (resId != 0) {
            return runCatching { androidx.core.content.res.ResourcesCompat.getFont(context, resId) }
                .getOrNull()
        }
        return runCatching { Typeface.createFromAsset(context.assets, "$fontId.ttf") }.getOrNull()
    }
}
