package ru.ratcraft.meshyou.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readUTF8Line
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import ru.ratcraft.meshyou.data.ai.AiChatMessage
import ru.ratcraft.meshyou.data.ai.AiChatRequest
import ru.ratcraft.meshyou.data.ai.AiChatResponse
import ru.ratcraft.meshyou.data.ai.AiEndpoint
import ru.ratcraft.meshyou.data.ai.AiErrorEnvelope
import ru.ratcraft.meshyou.data.ai.AiSseChunkDecoder
import ru.ratcraft.meshyou.data.ai.contentText
import ru.ratcraft.meshyou.data.ai.extractAiModelIds
import ru.ratcraft.meshyou.data.remote.AiApiService
import ru.ratcraft.meshyou.data.remote.ApiResponse
import ru.ratcraft.meshyou.data.remote.createPlatformHttpClient
import ru.ratcraft.meshyou.data.remote.meshJson

class AiRequestException(message: String) : Exception(message)

/**
 * Клиент сторонних OpenAI-совместимых API на Ktor 3.
 *
 * Ключ не логируется и не попадает в тексты ошибок.
 */
class AiRepository(
    private val json: Json = meshJson,
    private val httpClient: HttpClient = defaultHttpClient(),
) {
    private val apiService = AiApiService(httpClient)
    private val streamingClient: HttpClient by lazy {
        httpClient.config {
            install(HttpTimeout) {
                connectTimeoutMillis = 30_000L
                socketTimeoutMillis = STREAM_READ_TIMEOUT_MILLIS
                requestTimeoutMillis = STREAM_READ_TIMEOUT_MILLIS
            }
        }
    }
    private val streamingApiService by lazy { AiApiService(streamingClient) }

    suspend fun listModels(endpoint: AiEndpoint): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.listModels(
                baseUrl = endpoint.baseUrl,
                authorization = authorization(endpoint),
            )
            if (!response.isSuccessful) {
                return@withContext Result.failure(AiRequestException(httpError(response)))
            }
            Result.success(extractAiModelIds(response.body()))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure.asAiException())
        }
    }

    suspend fun complete(
        endpoint: AiEndpoint,
        userPrompt: String,
        systemPrompt: String = DEFAULT_SYSTEM_PROMPT,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.chat(
                baseUrl = endpoint.baseUrl,
                authorization = authorization(endpoint),
                request = AiChatRequest(
                    model = endpoint.model.trim(),
                    messages = listOf(
                        AiChatMessage(role = "system", content = systemPrompt),
                        AiChatMessage(role = "user", content = userPrompt),
                    ),
                ),
            )
            if (!response.isSuccessful) {
                return@withContext Result.failure(AiRequestException(httpError(response)))
            }
            val body = response.body()
                ?: return@withContext Result.failure(AiRequestException("Пустой ответ API."))
            body.error?.message?.takeIf { it.isNotBlank() }?.let {
                return@withContext Result.failure(AiRequestException(it))
            }
            val text = body.choices.firstOrNull()?.message?.content?.contentText()
                ?: body.choices.firstOrNull()?.text
            if (text.isNullOrBlank()) {
                Result.failure(AiRequestException("Модель вернула пустой ответ."))
            } else {
                Result.success(text.trim())
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure.asAiException())
        }
    }

    /**
     * Потоковый вариант [complete]. Каждый текст чанка сразу отдаётся в
     * [onDelta], поэтому UI может показывать ответ по мере генерации.
     *
     * Поддерживаются нормальный SSE (`text/event-stream`), ответ провайдера,
     * который проигнорировал `stream`, и чанки без префикса `data:`.
     */
    suspend fun completeStreaming(
        endpoint: AiEndpoint,
        userPrompt: String,
        systemPrompt: String = DEFAULT_SYSTEM_PROMPT,
        onDelta: (String) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val statement = streamingApiService.prepareChatStream(
                baseUrl = endpoint.baseUrl,
                authorization = authorization(endpoint),
                accept = "text/event-stream",
                request = AiChatRequest(
                    model = endpoint.model.trim(),
                    messages = listOf(
                        AiChatMessage(role = "system", content = systemPrompt),
                        AiChatMessage(role = "user", content = userPrompt),
                    ),
                    stream = true,
                ),
            )
            val text = statement.execute { response ->
                val status = response.status.value
                if (status !in 200..299) {
                    val rawErr = runCatching { response.bodyAsText() }.getOrDefault("")
                    throw AiRequestException(httpErrorFromRaw(status, rawErr))
                }
                val contentType = response.headers["Content-Type"].orEmpty()
                if (contentType.contains("application/json", ignoreCase = true)) {
                    readWholeBody(response.bodyAsText(), onDelta)
                } else {
                    readEventStream(response.bodyAsChannel(), onDelta)
                }
            }
            if (text.isBlank()) {
                Result.failure(AiRequestException("Модель вернула пустой ответ."))
            } else {
                Result.success(text.trim())
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure.asAiException())
        }
    }

    private fun readWholeBody(raw: String, onDelta: (String) -> Unit): String {
        val whole = parseWholeResponse(raw)
        if (!whole.isNullOrBlank()) {
            onDelta(whole)
            return whole
        }
        // Провайдер мог ответить SSE, несмотря на application/json.
        return readEventText(raw, onDelta)
    }

    private suspend fun readEventStream(
        channel: ByteReadChannel,
        onDelta: (String) -> Unit,
    ): String {
        val decoder = AiSseChunkDecoder(json)
        val full = StringBuilder()
        val rawBody = StringBuilder()
        while (!channel.isClosedForRead) {
            val line = channel.readUTF8Line() ?: break
            rawBody.append(line).append('\n')
            if (consumeStreamLine(line, decoder, full, onDelta)) break
        }
        if (full.isEmpty()) {
            val fallback = parseWholeResponse(rawBody.toString())
            if (!fallback.isNullOrBlank()) {
                onDelta(fallback)
                return fallback
            }
        }
        return full.toString()
    }

    private fun readEventText(raw: String, onDelta: (String) -> Unit): String {
        val decoder = AiSseChunkDecoder(json)
        val full = StringBuilder()
        raw.lineSequence().forEach { line ->
            consumeStreamLine(line, decoder, full, onDelta)
        }
        return full.toString()
    }

    /** Возвращает true, если сервер прислал `[DONE]`. */
    private fun consumeStreamLine(
        line: String,
        decoder: AiSseChunkDecoder,
        full: StringBuilder,
        onDelta: (String) -> Unit,
    ): Boolean {
        val clean = line.trimStart('\uFEFF')
        val trimmed = clean.trim()
        if (trimmed.isEmpty() || trimmed.startsWith(":") ||
            clean.startsWith("event:", ignoreCase = true)
        ) {
            return false
        }
        val payload = when {
            clean.startsWith("data:", ignoreCase = true) ->
                clean.substringAfter(':').trimStart()
            trimmed.startsWith("{") -> trimmed
            else -> return false
        }.trim()
        if (payload == "[DONE]") return true
        if (payload.isEmpty()) return false

        val delta = decoder.decode(payload)
        delta.error?.takeIf { it.isNotBlank() }?.let { throw AiRequestException(it) }
        val text = delta.text
        if (!text.isNullOrEmpty()) {
            full.append(text)
            onDelta(text)
        }
        return false
    }

    private fun parseWholeResponse(raw: String): String? {
        if (raw.isBlank()) return null
        val body = runCatching { json.decodeFromString<AiChatResponse>(raw) }.getOrNull()
            ?: return null
        body.error?.message?.takeIf { it.isNotBlank() }?.let {
            throw AiRequestException(it)
        }
        return body.choices.firstOrNull()?.message?.content?.contentText()
            ?: body.choices.firstOrNull()?.text
    }

    private fun authorization(endpoint: AiEndpoint): String? =
        endpoint.apiKey.trim().takeIf { it.isNotBlank() }?.let { "Bearer $it" }

    private fun httpError(response: ApiResponse<*>): String =
        httpErrorFromRaw(response.code(), response.errorBodyString().orEmpty())

    private fun httpErrorFromRaw(statusCode: Int, raw: String): String {
        val parsed = runCatching { json.decodeFromString<AiErrorEnvelope>(raw) }.getOrNull()
        val message = parsed?.error?.message
            ?.takeIf { it.isNotBlank() }
            ?: parsed?.message?.takeIf { it.isNotBlank() }
        return message ?: "HTTP $statusCode"
    }

    private fun Exception.asAiException(): AiRequestException {
        if (this is AiRequestException) return this
        val msg = message?.takeIf { it.isNotBlank() } ?: (this::class.simpleName ?: "Ошибка запроса")
        return AiRequestException(msg)
    }

    companion object {
        private const val DEFAULT_SYSTEM_PROMPT =
            "Ты решаешь задания ЦДЗ. Внимательно прочитай условие и варианты. " +
                "Верни только валидный JSON в формате из сообщения пользователя, без пояснений."
        private const val STREAM_READ_TIMEOUT_MILLIS = 300_000L

        private fun defaultHttpClient(): HttpClient = createPlatformHttpClient(true).config {
            install(ContentNegotiation) {
                json(meshJson)
            }
            install(HttpTimeout) {
                connectTimeoutMillis = 30_000L
                requestTimeoutMillis = 240_000L
                socketTimeoutMillis = 180_000L
            }
        }
    }
}
