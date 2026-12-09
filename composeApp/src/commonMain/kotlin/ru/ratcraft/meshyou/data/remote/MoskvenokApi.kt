package ru.ratcraft.meshyou.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class MoskvenokSettings(
    @SerialName("profile") val profile: List<Int>? = null,
    @SerialName("favorites") val favorites: List<Int>? = null
)

/**
 * Тело POST /settings/refresh.
 *
 * Официальное приложение вызывает этот запрос сразу после входа. Для нового
 * устройства именно он переводит сервер из состояния `202 refresh` в готовый
 * список документов. Платформа в теле не обязательна, но повторяет запрос My ID.
 */
@Serializable
data class MoskvenokSessionRefreshRequest(
    @SerialName("platform") val platform: String = "android"
)

@Serializable
data class MoskvenokSessionRefreshResponse(
    @SerialName("docs") val docs: Int? = null,
    @SerialName("favs") val favs: Int? = null,
    @SerialName("doc_usersettings_empty") val docUsersettingsEmpty: String? = null,
    @SerialName("refresh") val refresh: Int? = null,
    @SerialName("message") val message: String? = null
)

@Serializable
data class MoskvenokObjectsResponse(
    @SerialName("groups") val groups: List<MoskvenokGroup>? = null,
    @SerialName("refresh") val refresh: Int? = null,
    @SerialName("message") val message: String? = null
)

@Serializable
data class MoskvenokGroup(
    @SerialName("title") val title: String? = null,
    @SerialName("items") val items: List<MoskvenokItem>? = null
)

@Serializable
data class MoskvenokItem(
    @SerialName("type") val type: String? = null,
    @SerialName("id") val id: String? = null
)

@Serializable
data class MoskvenokDocumentResponse(
    @SerialName("doc_name") val docName: String? = null,
    @SerialName("barcode_payload") val barcodePayload: String? = null,
    @SerialName("barcode_valid_time") val barcodeValidTime: Long? = null,
    @SerialName("fields") val fields: List<MoskvenokField>? = null,
    @SerialName("refresh") val refresh: Int? = null,
    @SerialName("message") val message: String? = null
)

@Serializable
data class MoskvenokField(
    @SerialName("type") val type: String? = null,
    @SerialName("label") val label: String? = null,
    @SerialName("value") val value: String? = null
)

class MoskvenokApiService(private val client: HttpClient) {
    private val base = MoskvenokApi.BASE

    private suspend inline fun <reified T> getJson(
        url: String,
        headers: Map<String, String>
    ): ApiResponse<T> {
        return try {
            val resp = client.get(url) {
                headers.forEach { (k, v) ->
                    if (!k.equals("Content-Type", ignoreCase = true)) header(k, v)
                }
            }
            val code = resp.status.value
            val txt = runCatching { resp.bodyAsText() }.getOrDefault("")
            if (code !in 200..299) {
                return ApiResponse(statusCode = code, errorText = txt)
            }
            val parsed = if (txt.isBlank()) null else meshJson.decodeFromString<T>(txt)
            ApiResponse(statusCode = code, data = parsed)
        } catch (e: Exception) {
            ApiResponse(statusCode = 0, errorText = e.message)
        }
    }

    suspend fun objects(headers: Map<String, String>): ApiResponse<MoskvenokObjectsResponse> =
        getJson("$base/api/v3/edm/mp/objects", headers)

    suspend fun settings(headers: Map<String, String>): ApiResponse<MoskvenokSettings> =
        getJson("$base/api/v3/edm/mp/settings/docs", headers)

    suspend fun refreshSession(
        headers: Map<String, String>,
        body: MoskvenokSessionRefreshRequest
    ): ApiResponse<MoskvenokSessionRefreshResponse> {
        return try {
            val resp = client.post("$base/api/v3/edm/mp/settings/refresh") {
                headers.forEach { (k, v) ->
                    if (!k.equals("Content-Type", ignoreCase = true)) header(k, v)
                }
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            val code = resp.status.value
            val txt = runCatching { resp.bodyAsText() }.getOrDefault("")
            val parsed = if (txt.isNotBlank() && code in 200..299) {
                runCatching { meshJson.decodeFromString<MoskvenokSessionRefreshResponse>(txt) }.getOrNull()
            } else null
            ApiResponse(statusCode = code, data = parsed, errorText = if (code !in 200..299) txt else null)
        } catch (e: Exception) {
            ApiResponse(statusCode = 0, errorText = e.message)
        }
    }

    suspend fun saveSettings(
        headers: Map<String, String>,
        body: MoskvenokSettings
    ): ApiResponse<JsonElement> {
        return try {
            val resp = client.post("$base/api/v3/edm/mp/settings/docs") {
                headers.forEach { (k, v) ->
                    if (!k.equals("Content-Type", ignoreCase = true)) header(k, v)
                }
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            val code = resp.status.value
            val txt = runCatching { resp.bodyAsText() }.getOrDefault("")
            val parsed = if (txt.isNotBlank() && code in 200..299) {
                runCatching { meshJson.parseToJsonElement(txt) }.getOrNull()
            } else null
            ApiResponse(statusCode = code, data = parsed, errorText = if (code !in 200..299) txt else null)
        } catch (e: Exception) {
            ApiResponse(statusCode = 0, errorText = e.message)
        }
    }

    suspend fun document(
        url: String,
        headers: Map<String, String>
    ): ApiResponse<MoskvenokDocumentResponse> = getJson(url, headers)
}

object MoskvenokApi {

    const val BASE = "https://id.mos.ru"
    const val MOSKVENOK_DOC_ID = 22
    private const val PLATFORM = "android"
    private const val CALLBACK_MARK = "/api/v1/edm/auth/login_callback/"
    private const val MIN_REFRESH_SECONDS = 1
    private const val MAX_REFRESH_SECONDS = 30
    private const val DEFAULT_REFRESH_SECONDS = 5

    private const val API_UA = "mosdoc/2.17.0-store.3005 (Android; ONEPLUS CPH2719; 16)"
    private const val OAUTH_UA =
        "Mozilla/5.0 (X11; Linux x86_64; rv:160.0) Gecko/20100101 Firefox/160.0"

    private val EPHEMERAL = setOf("fm", "origin", "oauth_az", "css", "forLinking")
    private val MOSID_LINK = Regex("mosid://[^\"'\\s<>]+")
    private val SESSION_ID_PARAM = Regex("[?&]session_id=([^&\"'\\s<>]+)")
    private val UUID_FORMAT =
        Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

    data class SessionResult(
        val sessionId: String,
        val cookies: Map<String, String>
    )

    fun service(client: HttpClient): MoskvenokApiService = MoskvenokApiService(client)

    fun headers(session: String, device: String, forceRefresh: Boolean = false): Map<String, String> =
        buildMap {
            put("User-Agent", API_UA)
            put("Accept", "application/json")
            put("Content-Type", "application/json")
            put("x-sessionid", session)
            put("x-deviceid", device)
            if (forceRefresh) put("x-force-refresh", "true")
        }

    fun documentUrl(docId: String): String =
        "$BASE/api/v3/edm/mp/documents/$docId?type=mesh"

    fun canMergeSettings(settings: MoskvenokSettings?): Boolean =
        settings != null && (settings.profile != null || settings.favorites != null)

    fun withDocEnabled(
        settings: MoskvenokSettings,
        docId: Int = MOSKVENOK_DOC_ID
    ): MoskvenokSettings {
        val profile = settings.profile.orEmpty()
        val favorites = settings.favorites.orEmpty()
        return MoskvenokSettings(
            profile = if (docId in profile) profile else profile + docId,
            favorites = if (docId in favorites) favorites else favorites + docId
        )
    }

    fun isDocEnabled(settings: MoskvenokSettings?, docId: Int = MOSKVENOK_DOC_ID): Boolean =
        settings?.profile.orEmpty().contains(docId)

    fun isEnabled(response: MoskvenokObjectsResponse?): Boolean =
        response?.groups.orEmpty().any { group ->
            group.title == "Москвёнок" ||
                group.items.orEmpty().any { it.type == "mesh" }
        }

    fun isProcessing(response: MoskvenokObjectsResponse?): Boolean =
        response?.refresh?.let { it > 0 } == true

    fun isProcessing(response: MoskvenokDocumentResponse?): Boolean =
        response?.refresh?.let { it > 0 } == true

    fun isProcessing(response: MoskvenokSessionRefreshResponse?): Boolean =
        response?.refresh?.let { it > 0 } == true

    /**
     * Официальное приложение (ru.mos.myid) при HTTP 202 / `refresh` показывает
     * экран «Идёт обработка документов» и повторяет запрос через `refresh` секунд.
     *
     * `refresh` — это пауза в секундах, а не флаг: сервер присылает `1`, `5` и т.п.
     * Значение ограничиваем, чтобы не зависнуть на минуты и не спамить сервер.
     */
    fun refreshDelayMs(refresh: Int?): Long {
        val seconds = refresh
            ?.takeIf { it > 0 }
            ?.coerceIn(MIN_REFRESH_SECONDS, MAX_REFRESH_SECONDS)
            ?: DEFAULT_REFRESH_SECONDS
        return seconds * 1_000L
    }

    fun barcodePayload(document: MoskvenokDocumentResponse?): String? =
        document?.barcodePayload
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }

    fun validTimeMs(document: MoskvenokDocumentResponse?): Long =
        document?.barcodeValidTime?.takeIf { it > 0L } ?: 0L

    fun currentFields(document: MoskvenokDocumentResponse?): List<Pair<String, String>> =
        document?.fields.orEmpty()
            .filter { it.type == "docname" }
            .map { field ->
                field.label.orEmpty().trim() to field.value.orEmpty().trim()
            }
            .filter { (label, value) -> label.isNotBlank() || value.isNotBlank() }

    fun meshDocId(response: MoskvenokObjectsResponse?, studentUuid: String?): String? {
        val fromServer = response?.groups.orEmpty()
            .asSequence()
            .flatMap { it.items.orEmpty().asSequence() }
            .firstOrNull { it.type == "mesh" }
            ?.id
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        if (fromServer != null) return fromServer

        return studentUuid
            ?.trim()
            ?.takeIf { UUID_FORMAT.matches(it) }
            ?.let { "combined/mesh/${it}_mesh_bal" }
    }

    suspend fun obtainSession(
        jar: Map<String, String>,
        device: String,
        client: HttpClient
    ): SessionResult? {
        val cookies = LinkedHashMap(jar).apply { keys.removeAll(EPHEMERAL) }
        val htmlAccept = "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8"

        val start = http(
            client = client,
            url = "$BASE/api/v3/edm/auth/login/$device/$PLATFORM",
            cookies = cookies,
            accept = htmlAccept
        ) ?: return null
        if (start.code != 302) return null
        val location = start.location ?: return null
        storeCookies(start, cookies)
        start.cookies["sessionid"]?.takeIf { it.isNotBlank() }?.let { cookies["sessionid"] = it }

        var url = stripParam(location, "prompt")
        var callbackHtml: String? = null
        for (hop in 0 until 15) {
            val response = http(
                client = client,
                url = url,
                cookies = cookies,
                accept = htmlAccept
            ) ?: return null
            storeCookies(response, cookies)
            val next = response.location
            if (response.code in 300..399 && next != null) {
                val target = resolve(url, next)
                if (target.contains(CALLBACK_MARK)) {
                    val callback = http(
                        client = client,
                        url = target,
                        cookies = cookies,
                        accept = htmlAccept
                    ) ?: return null
                    storeCookies(callback, cookies)
                    callbackHtml = callback.body
                    break
                }
                url = target
            } else {
                break
            }
        }

        val html = callbackHtml ?: return null
        val sessionId = sessionFromMosid(html)
            ?: cookies["sessionid"]?.takeIf { it.isNotBlank() }
            ?: return null
        return SessionResult(sessionId, cookies)
    }

    internal fun sessionFromMosid(html: String): String? =
        MOSID_LINK.find(html)?.value?.let { link ->
            SESSION_ID_PARAM.find(link)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
        }

    internal fun stripParam(url: String, name: String): String {
        val qIdx = url.indexOf('?')
        if (qIdx < 0) return url
        val fragIdx = url.indexOf('#', qIdx)
        val base = url.substring(0, qIdx)
        val query = if (fragIdx >= 0) url.substring(qIdx + 1, fragIdx) else url.substring(qIdx + 1)
        val fragment = if (fragIdx >= 0) url.substring(fragIdx) else ""
        val parts = query.split('&')
        val kept = parts.filterNot { it.startsWith("$name=") }
        return if (kept.size == parts.size) {
            url
        } else if (kept.isEmpty()) {
            "$base$fragment"
        } else {
            "$base?${kept.joinToString("&")}$fragment"
        }
    }

    private data class HttpResult(
        val code: Int,
        val location: String?,
        val cookies: Map<String, String>,
        val body: String
    )

    private suspend fun http(
        client: HttpClient,
        url: String,
        cookies: Map<String, String>,
        accept: String
    ): HttpResult? = runCatching {
        val response = client.get(url) {
            header("User-Agent", OAUTH_UA)
            header("Accept", accept)
            header("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.8")
            header("Referer", "$BASE/")
            if (cookies.isNotEmpty()) {
                header("Cookie", cookies.entries.joinToString("; ") { "${it.key}=${it.value}" })
            }
        }
        val setCookies = response.headers.getAll("Set-Cookie").orEmpty()
            .mapNotNull { parseSetCookie(it) }
            .toMap()
        HttpResult(
            code = response.status.value,
            location = response.headers["Location"],
            cookies = setCookies,
            body = runCatching { response.bodyAsText() }.getOrDefault("")
        )
    }.getOrNull()

    private fun storeCookies(result: HttpResult, cookies: MutableMap<String, String>) {
        cookies.putAll(result.cookies)
    }

    private fun parseSetCookie(raw: String): Pair<String, String>? {
        val pair = raw.substringBefore(';').trim()
        val separator = pair.indexOf('=')
        if (separator <= 0) return null
        val name = pair.substring(0, separator).trim()
        val value = pair.substring(separator + 1).trim()
        return if (name.isBlank() || value.isBlank()) null else name to value
    }

    private fun resolve(base: String, location: String): String {
        if (location.startsWith("http://", ignoreCase = true) || location.startsWith("https://", ignoreCase = true)) {
            return location
        }
        val parsed = ParsedUrl.parse(base)
        val origin = "${parsed.scheme.ifBlank { "https" }}://${parsed.host}"
        return if (location.startsWith("/")) {
            "$origin$location"
        } else {
            val baseDir = parsed.path.substringBeforeLast('/', "")
            "$origin$baseDir/$location"
        }
    }

    internal fun parseJson(raw: String?): JsonElement? =
        runCatching { raw?.let { meshJson.parseToJsonElement(it) } }.getOrNull()
}
