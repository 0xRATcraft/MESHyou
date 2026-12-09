package ru.ratcraft.meshyou.data.ai

import kotlinx.serialization.encodeToString
import ru.ratcraft.meshyou.data.local.SessionManager
import ru.ratcraft.meshyou.data.remote.meshJson
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Хранит OpenAI-совместимые API в тех же настройках, что и токены
 * сессии. Отдельный слой хранения не нужен.
 */
class AiEndpointStore(private val sessionManager: SessionManager) {

    fun load(): AiEndpointConfig {
        val raw = sessionManager.aiEndpointsJson
        if (raw.isNullOrBlank()) return AiEndpointConfig()
        return runCatching {
            meshJson.decodeFromString<AiEndpointConfig>(raw)
        }.getOrDefault(AiEndpointConfig()).sanitized()
    }

    fun save(config: AiEndpointConfig): AiEndpointConfig {
        val clean = config.sanitized()
        sessionManager.aiEndpointsJson = meshJson.encodeToString(clean)
        return clean
    }

    fun activeReadyEndpoint(): AiEndpoint? = load().activeReadyEndpoint()

    @OptIn(ExperimentalUuidApi::class)
    fun upsert(endpoint: AiEndpoint): AiEndpointConfig {
        val id = endpoint.id.ifBlank { Uuid.random().toString() }
        return save(load().withEndpoint(endpoint.copy(id = id)))
    }

    fun delete(id: String): AiEndpointConfig =
        save(load().withoutEndpoint(id))

    fun setActive(id: String): AiEndpointConfig =
        save(load().withActive(id))

    private fun AiEndpointConfig.sanitized(): AiEndpointConfig {
        val seen = linkedSetOf<String>()
        val clean = endpoints.mapNotNull { raw ->
            val endpoint = raw.normalized()
            if (endpoint.id.isBlank() || !seen.add(endpoint.id)) return@mapNotNull null
            endpoint
        }
        val cleanActive = activeId?.takeIf { id -> clean.any { it.id == id } }
            ?: clean.firstOrNull { it.isReady() }?.id
            ?: clean.firstOrNull()?.id
        return copy(endpoints = clean, activeId = cleanActive)
    }
}
