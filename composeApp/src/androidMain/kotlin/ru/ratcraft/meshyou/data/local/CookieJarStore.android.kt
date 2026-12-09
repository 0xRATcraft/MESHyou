package ru.ratcraft.meshyou.data.local

import android.webkit.CookieManager

actual suspend fun collectPlatformWebViewCookies(urls: List<String>): Map<String, String> {
    val cookies = LinkedHashMap<String, String>()
    runCatching {
        val manager = CookieManager.getInstance()
        urls.forEach { url ->
            cookies.putAll(CookieJarStore.parseCookieHeader(manager.getCookie(url)))
        }
    }
    return cookies
}
