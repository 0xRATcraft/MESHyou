@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package ru.mesh.expressive.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.ObjCSignatureOverride
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSHTTPCookieDomain
import platform.Foundation.NSHTTPCookieMaximumAge
import platform.Foundation.NSHTTPCookieName
import platform.Foundation.NSHTTPCookiePath
import platform.Foundation.NSHTTPCookieSecure
import platform.Foundation.NSHTTPCookieValue
import platform.Foundation.NSError
import platform.darwin.NSObject
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKHTTPCookieStore
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKUserScript
import platform.WebKit.WKUserScriptInjectionTime
import platform.WebKit.WKWebView
import platform.WebKit.evaluateJavaScript
import platform.WebKit.evaluateJavaScript

@Composable
actual fun rememberPlatformTestWebViewController(): PlatformTestWebViewController {
    return remember { PlatformTestWebViewController(supportsAiExtraction = false) }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformTestWebView(
    url: String,
    title: String,
    authToken: String,
    contingentGuid: String,
    isCollege: Boolean,
    apiSchoolUrl: String,
    apiBaseUrl: String,
    isGosuslugiProvider: Boolean,
    epguSessionId: String,
    epguAccessToken: String,
    epguUserId: String,
    isDarkTheme: Boolean,
    controller: PlatformTestWebViewController,
    onProgressChanged: (Int) -> Unit,
    onLoadingChanged: (Boolean) -> Unit,
    onErrorChanged: (String?) -> Unit,
    onAiPromptExtracted: (String) -> Unit,
    modifier: Modifier
) {
    val progressState = rememberUpdatedState(onProgressChanged)
    val loadingState = rememberUpdatedState(onLoadingChanged)
    val errorState = rememberUpdatedState(onErrorChanged)
    var webViewRef by remember { mutableStateOf<WKWebView?>(null) }
    var navigationDelegateRef by remember { mutableStateOf<MeshTestWebViewNavigationDelegate?>(null) }

    DisposableEffect(controller) {
        onDispose { controller.onReload = null }
    }

    LaunchedEffect(isDarkTheme, webViewRef) {
        webViewRef?.evaluateJavaScript(javaScriptString = buildThemeScript(isDarkTheme), completionHandler = null)
    }

    key(
        url,
        authToken,
        contingentGuid,
        isCollege,
        apiSchoolUrl,
        apiBaseUrl,
        isGosuslugiProvider,
        epguSessionId,
        epguAccessToken,
        epguUserId
    ) {
        UIKitView(
            factory = {
                val webView = WKWebView()
                webViewRef = webView

                val cookieTargets = listOf(
                    apiSchoolUrl,
                    apiBaseUrl,
                    "https://school.mos.ru",
                    "https://uchebnik.mos.ru"
                ).distinct()
                val allowedHosts = if (authToken.isNotBlank()) {
                    cookieTargets.mapNotNull(::hostFor).toSet()
                } else {
                    emptySet()
                }
                webView.configuration.userContentController.addUserScript(
                    WKUserScript(
                        buildDocumentStartScript(allowedHosts, isDarkTheme),
                        WKUserScriptInjectionTime.WKUserScriptInjectionTime.WKUserScriptInjectionTimeAtDocumentStart,
                        true
                    )
                )

                val delegate = MeshTestWebViewNavigationDelegate(
                    onProgress = { value -> progressState.value(value) },
                    onLoading = { value -> loadingState.value(value) },
                    onError = { value -> errorState.value(value) }
                )
                webView.navigationDelegate = delegate
                navigationDelegateRef = delegate

                val requestUrl = NSURL.URLWithString(url)
                if (requestUrl == null) {
                    loadingState.value(false)
                    progressState.value(0)
                    errorState.value("Некорректная ссылка для теста")
                } else {
                    loadingState.value(true)
                    progressState.value(0)
                    val cookieSpecs = buildCookieSpecs(
                        authToken = authToken,
                        contingentGuid = contingentGuid,
                        isCollege = isCollege,
                        apiSchoolUrl = apiSchoolUrl,
                        apiBaseUrl = apiBaseUrl,
                        epguSessionId = epguSessionId,
                        epguAccessToken = epguAccessToken,
                        epguUserId = epguUserId
                    )
                    loadAfterCookies(webView, requestUrl, cookieSpecs)
                }
                webView
            },
            update = { webView ->
                controller.onReload = {
                    errorState.value(null)
                    loadingState.value(true)
                    progressState.value(0)
                    webView.reload()
                }
            },
            modifier = modifier.fillMaxSize()
        )
    }
}

private data class TestWebCookie(
    val name: String,
    val value: String,
    val domain: String,
    val secure: Boolean = true,
    val expiresImmediately: Boolean = false
)

private val meshCookieRoots = listOf(
    "mos.ru",
    "mosreg.ru",
    "tatar.ru",
    "admoblkaluga.ru",
    "05edu.ru",
    "72to.ru",
    "yanao.ru",
    "edu35.ru",
    "mso51.ru",
    "tvobr.ru",
    "edurb.ru"
)

private fun hostFor(url: String): String? =
    NSURL.URLWithString(url)?.host?.lowercase()?.takeIf { it.isNotBlank() }

private fun meshCookieDomain(host: String): String? =
    meshCookieRoots.firstOrNull { root -> host == root || host.endsWith(".$root") }?.let { ".$it" }

private fun buildCookieSpecs(
    authToken: String,
    contingentGuid: String,
    isCollege: Boolean,
    apiSchoolUrl: String,
    apiBaseUrl: String,
    epguSessionId: String,
    epguAccessToken: String,
    epguUserId: String
): List<TestWebCookie> {
    val cookies = mutableListOf<TestWebCookie>()
    val epguSession = epguSessionId.trim()
    val epguToken = epguAccessToken.trim()
    val epguUser = epguUserId.trim()
    if (epguSession.isNotBlank() || epguToken.isNotBlank() || epguUser.isNotBlank()) {
        if (epguSession.isNotBlank()) cookies += TestWebCookie("sp_session", epguSession, ".gosuslugi.ru")
        if (epguToken.isNotBlank()) cookies += TestWebCookie("acc_t", epguToken, ".gosuslugi.ru")
        if (epguUser.isNotBlank()) cookies += TestWebCookie("u", epguUser, ".gosuslugi.ru")
    }

    if (authToken.isNotBlank()) {
        val targets = listOf(
            apiSchoolUrl,
            apiBaseUrl,
            "https://school.mos.ru",
            "https://uchebnik.mos.ru"
        ).distinct()
        val rolePair = if (isCollege) "2:32" else "2:1"
        targets.mapNotNull(::hostFor).forEach { host ->
            val sharedDomain = meshCookieDomain(host)
            val clearDomains = buildList {
                add(host)
                if (sharedDomain != null && sharedDomain != host) add(sharedDomain)
            }
            clearDomains.forEach { domain ->
                cookies += TestWebCookie("auth_token", "", domain, expiresImmediately = true)
                cookies += TestWebCookie("token", "", domain, expiresImmediately = true)
            }
            val cookieDomain = sharedDomain ?: host
            cookies += TestWebCookie("aupd_token", authToken, cookieDomain)
            cookies += TestWebCookie("aupd_current_role", rolePair, cookieDomain)
            if (contingentGuid.isNotBlank()) {
                cookies += TestWebCookie("student_person_id", contingentGuid, cookieDomain)
            }
        }
    }

    return cookies.distinct()
}

private fun toNativeCookie(spec: TestWebCookie): NSHTTPCookie? {
    val properties = mutableMapOf<Any?, Any?>(
        NSHTTPCookieName to spec.name,
        NSHTTPCookieValue to spec.value,
        NSHTTPCookieDomain to spec.domain,
        NSHTTPCookiePath to "/"
    )
    if (spec.secure) properties[NSHTTPCookieSecure] = "TRUE"
    if (spec.expiresImmediately) properties[NSHTTPCookieMaximumAge] = "0"
    return NSHTTPCookie.cookieWithProperties(properties)
}

@OptIn(ExperimentalForeignApi::class)
private fun loadAfterCookies(
    webView: WKWebView,
    requestUrl: NSURL,
    cookieSpecs: List<TestWebCookie>
) {
    val request = NSURLRequest.requestWithURL(requestUrl)
    val cookies = cookieSpecs.mapNotNull(::toNativeCookie)
    if (cookies.isEmpty()) {
        webView.loadRequest(request)
        return
    }

    val cookieStore: WKHTTPCookieStore = webView.configuration.websiteDataStore.httpCookieStore
    var remaining = cookies.size
    var didLoad = false
    cookies.forEach { cookie ->
        cookieStore.setCookie(cookie) {
            remaining -= 1
            if (remaining <= 0 && !didLoad) {
                didLoad = true
                webView.loadRequest(request)
            }
        }
    }
}

private fun buildDocumentStartScript(allowedHosts: Set<String>, isDarkTheme: Boolean): String {
    val hostList = allowedHosts.joinToString(",") { "'${it.replace("\\", "\\\\").replace("'", "\\'")}'" }
    val colorScheme = if (isDarkTheme) "dark" else "light"
    return """
        (() => {
          const applyTheme = () => {
            if (document.documentElement) document.documentElement.style.colorScheme = '$colorScheme';
          };
          if (document.readyState === 'loading') {
            document.addEventListener('DOMContentLoaded', applyTheme, { once: true });
          } else {
            applyTheme();
          }
          const host = (location.hostname || '').toLowerCase();
          if ([$hostList].includes(host)) {
            document.cookie = 'auth_token=; Path=/; Max-Age=0';
            document.cookie = 'token=; Path=/; Max-Age=0';
          }
        })();
    """.trimIndent()
}

private fun buildThemeScript(isDarkTheme: Boolean): String {
    val colorScheme = if (isDarkTheme) "dark" else "light"
    return "if (document.documentElement) document.documentElement.style.colorScheme = '$colorScheme';"
}

private class MeshTestWebViewNavigationDelegate(
    private val onProgress: (Int) -> Unit,
    private val onLoading: (Boolean) -> Unit,
    private val onError: (String?) -> Unit
) : NSObject(), WKNavigationDelegateProtocol {
    @ObjCSignatureOverride
    @ObjCSignatureOverride
    override fun webView(webView: WKWebView, didStartProvisionalNavigation: WKNavigation?) {
        onError(null)
        onLoading(true)
        onProgress(5)
    }

    @ObjCSignatureOverride
    @ObjCSignatureOverride
    override fun webView(webView: WKWebView, didCommitNavigation: WKNavigation?) {
        onProgress(60)
    }

    @ObjCSignatureOverride
    @ObjCSignatureOverride
    override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
        onLoading(false)
        onProgress(100)
    }

    @ObjCSignatureOverride
    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailProvisionalNavigation: WKNavigation?,
        withError: NSError
    ) {
        reportFailure(withError)
    }

    @ObjCSignatureOverride
    @ObjCSignatureOverride
    override fun webView(webView: WKWebView, didFailNavigation: WKNavigation?, withError: NSError) {
        reportFailure(withError)
    }

    private fun reportFailure(error: NSError) {
        onLoading(false)
        onProgress(0)
        if (error.code.toInt() != -999) {
            onError("Не удалось открыть страницу: ${error.localizedDescription}")
        }
    }
}
