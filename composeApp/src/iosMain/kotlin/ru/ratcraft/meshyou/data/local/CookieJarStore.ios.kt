package ru.ratcraft.meshyou.data.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSHTTPCookieStorage
import platform.Foundation.NSURL
import platform.WebKit.WKWebsiteDataStore
import kotlin.coroutines.resume

actual suspend fun collectPlatformWebViewCookies(urls: List<String>): Map<String, String> {
    val cookies = LinkedHashMap<String, String>()
    val storage = NSHTTPCookieStorage.sharedHTTPCookieStorage
    urls.forEach { rawUrl ->
        val nsUrl = NSURL.URLWithString(rawUrl) ?: return@forEach
        val urlCookies = storage.cookiesForURL(nsUrl) as? List<*> ?: return@forEach
        urlCookies.forEach { item ->
            val cookie = item as? NSHTTPCookie ?: return@forEach
            val name = cookie.name
            val value = cookie.value
            if (name.isNotBlank() && value.isNotBlank()) {
                cookies[name] = value
            }
        }
    }

    val targetHosts = urls.mapNotNull { NSURL.URLWithString(it)?.host?.lowercase() }.toSet()
    val wkCookies = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine<List<NSHTTPCookie>> { cont ->
            WKWebsiteDataStore.defaultDataStore().httpCookieStore.getAllCookies { list ->
                val result = (list as? List<*>)?.mapNotNull { it as? NSHTTPCookie }.orEmpty()
                if (cont.isActive) cont.resume(result)
            }
        }
    }
    wkCookies.forEach { cookie ->
        val domain = cookie.domain.trimStart('.').lowercase()
        val matchesHost = targetHosts.isEmpty() || targetHosts.any { host ->
            host == domain || host.endsWith(".$domain")
        }
        if (matchesHost && cookie.name.isNotBlank() && cookie.value.isNotBlank()) {
            cookies[cookie.name] = cookie.value
        }
    }
    return cookies
}
