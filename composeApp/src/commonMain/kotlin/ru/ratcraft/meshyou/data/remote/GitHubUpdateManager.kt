package ru.ratcraft.meshyou.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class GitHubReleaseInfo(
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val desktopDownloadUrl: String? = null
)

class GitHubUpdateManager(
    private val httpClient: HttpClient = createConfiguredHttpClient()
) {
    companion object {
        private const val GITHUB_REPO = "0xRATcraft/MESHyou"
        private const val BUFFER_SIZE = 32 * 1024
    }

    suspend fun checkForUpdates(): GitHubReleaseInfo? = withContext(Dispatchers.IO) {
        try {
            val response = httpClient.get("https://api.github.com/repos/$GITHUB_REPO/releases?per_page=30") {
                header("User-Agent", "MESHyou-KMP")
                header("Accept", "application/vnd.github+json")
            }

            if (response.status.isSuccess()) {
                val releases = meshJson.parseToJsonElement(response.bodyAsText()).jsonArray
                    .mapNotNull { runCatching { it.jsonObject }.getOrNull() }
                    .filter { it["draft"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() != true }
                // Берём реально максимальную версию: /releases/latest может указывать
                // на старый релиз, если новые помечены prerelease — из-за этого
                // приложение предлагало «обновиться» на более старую сборку.
                val best = releases.maxWithOrNull(
                    Comparator { left, right ->
                        compareVersions(
                            left["tag_name"]?.jsonPrimitive?.content ?: "",
                            right["tag_name"]?.jsonPrimitive?.content ?: ""
                        )
                    }
                ) ?: return@withContext null

                val tagName = best["tag_name"]?.jsonPrimitive?.content ?: ""
                val name = best["name"]?.jsonPrimitive?.content ?: tagName
                val body = best["body"]?.jsonPrimitive?.content ?: ""
                val htmlUrl = best["html_url"]?.jsonPrimitive?.content
                    ?: "https://github.com/$GITHUB_REPO/releases/latest"

                var apkDownloadUrl: String? = null
                var winMsiUrl: String? = null
                var winExeUrl: String? = null
                var winZipUrl: String? = null
                var linuxUrl: String? = null
                val assets = best["assets"]?.jsonArray
                if (assets != null) {
                    for (elem in assets) {
                        val asset = elem.jsonObject
                        val assetName = asset["name"]?.jsonPrimitive?.content ?: ""
                        val url = asset["browser_download_url"]?.jsonPrimitive?.content ?: continue
                        val lower = assetName.lowercase()
                        when {
                            lower.endsWith(".apk") && apkDownloadUrl == null -> apkDownloadUrl = url
                            lower.endsWith(".msi") && winMsiUrl == null -> winMsiUrl = url
                            lower.endsWith(".exe") && winExeUrl == null -> winExeUrl = url
                            lower.contains("win") && lower.endsWith(".zip") && winZipUrl == null -> winZipUrl = url
                            (lower.endsWith(".appimage") || lower.endsWith(".deb")) && linuxUrl == null -> linuxUrl = url
                        }
                    }
                }
                val desktopDownloadUrl = winMsiUrl ?: winExeUrl ?: winZipUrl ?: linuxUrl

                val currentVersion = getCurrentAppVersion()
                if (isNewerVersion(tagName, currentVersion)) {
                    return@withContext GitHubReleaseInfo(
                        tagName = tagName,
                        name = name,
                        body = body,
                        htmlUrl = htmlUrl,
                        apkDownloadUrl = apkDownloadUrl,
                        desktopDownloadUrl = desktopDownloadUrl,
                    )
                }
            }
        } catch (_: Exception) {
        }
        null
    }

    private fun parseVersionParts(tag: String): List<Int> =
        tag.trim()
            .removePrefix("v")
            .removePrefix("V")
            .split('.', '-', '+', '_')
            .mapNotNull { it.toIntOrNull() }
            .ifEmpty { listOf(0) }

    private fun compareVersions(remoteTag: String, currentVersion: String): Int {
        val rParts = parseVersionParts(remoteTag)
        val cParts = parseVersionParts(currentVersion)
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean =
        compareVersions(remoteTag, currentVersion) > 0

    suspend fun downloadUpdate(
        downloadUrl: String,
        tagName: String,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val safeTag = tagName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val ext = downloadUrl.substringBefore('?').substringAfterLast('.', "apk")
            .lowercase()
            .takeIf { it.matches(Regex("[a-z0-9]{2,10}")) } ?: "apk"
        val cacheDir = getPlatformCacheDir().trimEnd('/', '\\')
        val outPath = "$cacheDir/mesh_update_$safeTag.$ext"
        val tempPath = "$cacheDir/mesh_update_$safeTag.$ext.part"
        deleteFileIfExists(outPath)
        deleteFileIfExists(tempPath)

        try {
            httpClient.prepareGet(downloadUrl) {
                header("User-Agent", "MESHyou-KMP")
            }.execute { resp ->
                if (!resp.status.isSuccess()) {
                    throw IllegalStateException("HTTP ${resp.status.value}")
                }
                val totalBytes = resp.contentLength() ?: -1L
                val channel = resp.bodyAsChannel()
                val buf = ByteArray(BUFFER_SIZE)
                var downloaded = 0L
                var isFirstChunk = true
                while (!channel.isClosedForRead) {
                    val read = channel.readAvailable(buf, 0, buf.size)
                    if (read <= 0) break
                    val slice = if (read == buf.size) buf else buf.copyOf(read)
                    writeFileBytes(tempPath, slice, append = !isFirstChunk)
                    isFirstChunk = false
                    downloaded += read
                    if (totalBytes > 0L) {
                        onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }

            if (!renameFile(tempPath, outPath)) {
                throw IllegalStateException("Не удалось сохранить файл обновления")
            }
            onProgress(1f)
            Result.success(outPath)
        } catch (e: CancellationException) {
            deleteFileIfExists(tempPath)
            throw e
        } catch (e: Exception) {
            deleteFileIfExists(tempPath)
            Result.failure(e)
        }
    }
}
