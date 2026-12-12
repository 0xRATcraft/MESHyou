package ru.ratcraft.meshyou.data.remote

import io.ktor.client.HttpClient
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.ratcraft.meshyou.plugin.fsFileSize
import ru.ratcraft.meshyou.plugin.sha256Hex

@Serializable
data class PluginCatalog(
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("plugins_count") val pluginsCount: Int = 0,
    val plugins: List<PluginCatalogEntry> = emptyList()
)

@Serializable
data class PluginCatalogEntry(
    val id: String = "",
    val name: String = "",
    val version: String = "",
    val author: String? = null,
    val description: String? = null,
    val icon: String? = null,
    @SerialName("download_url") val downloadUrl: String = "",
    @SerialName("size_bytes") val sizeBytes: Long? = null,
    val sha256: String = "",
    @SerialName("api_version") val apiVersion: Int = 1,
    @SerialName("min_app_version") val minAppVersion: String? = null,
    val category: String? = null,
    val tags: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    @SerialName("memory_recommended_mb") val memoryRecommendedMb: Int? = null,
    @SerialName("memory_min_mb") val memoryMinMb: Int? = null,
    val libraries: List<String> = emptyList(),
    val connectors: List<String> = emptyList(),
    @SerialName("updated_at") val updatedAt: String = "",
    val verified: Boolean = false,
    val screenshots: List<String> = emptyList()
)

/**
 * Клиент каталога плагинов (GitFlic). Ответ кэшируется в памяти на 10 минут;
 * проверка обновлений выполняется только при открытии вкладки «Плагины».
 */
class PluginCatalogService(
    private val httpClient: HttpClient = createConfiguredHttpClient()
) {
    companion object {
        const val CATALOG_URL =
            "https://gitflic.ru/project/ratcraft/meshyou-plugins/blob/raw?file=plugins.json"
        private const val CACHE_TTL_MS = 10 * 60 * 1000L
        private const val MAX_PACKAGE_BYTES = 5L * 1024 * 1024
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private var cached: PluginCatalog? = null
    private var cachedAt: Long = 0L

    suspend fun fetch(force: Boolean = false, nowMs: Long = currentTimeMillis()): Result<PluginCatalog> {
        val cachedValue = cached
        if (!force && cachedValue != null && nowMs - cachedAt < CACHE_TTL_MS) {
            return Result.success(cachedValue)
        }
        return runCatching {
            withContext(NonCancellable) {
            val response = httpClient.get(CATALOG_URL) {
                header("User-Agent", "MESHyou-KMP")
                header("Accept", "application/json")
            }
            if (!response.status.isSuccess()) {
                throw IllegalStateException("Каталог недоступен: HTTP ${response.status.value}")
            }
            val parsed = json.decodeFromString(PluginCatalog.serializer(), response.bodyAsText())
            cached = parsed
            cachedAt = nowMs
            parsed
            }
        }
    }

    /** Скачивает пакет, проверяет размер и sha256, сохраняет по указанному пути. */
    suspend fun downloadPackage(
        entry: PluginCatalogEntry,
        destinationPath: String
    ): Result<Unit> = runCatching {
        if (entry.downloadUrl.isBlank()) throw IllegalArgumentException("Нет ссылки на пакет")
        val response = httpClient.get(entry.downloadUrl) {
            header("User-Agent", "MESHyou-KMP")
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Не удалось скачать пакет: HTTP ${response.status.value}")
        }
        val bytes = response.body<ByteArray>()
        if (bytes.size.toLong() > MAX_PACKAGE_BYTES) {
            throw IllegalStateException("Пакет больше 5 МиБ")
        }
        val expected = entry.sha256
        if (expected.isBlank()) {
            throw IllegalStateException("В каталоге нет sha256 — установка запрещена")
        }
        if (!sha256Hex(bytes).equals(expected, ignoreCase = true)) {
            throw IllegalStateException("sha256 пакета не совпадает с каталогом")
        }
        writeFileBytes(destinationPath, bytes, append = false)
        if (fsFileSize(destinationPath) <= 0L) {
            throw IllegalStateException("Не удалось сохранить пакет")
        }
    }
}

private fun currentTimeMillis(): Long = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
