package ru.ratcraft.meshyou.data.remote

data class CdzAttemptRef(
    val challenge: String,
    val attempt: Long
)

/**
 * Проверяет, что ссылка ведёт на сохранённый результат попытки ЦДЗ, а не на
 * запуск нового теста или произвольную страницу uchebnik.
 *
 * Формат: `https://uchebnik.mos.ru/exam/challenge/{challenge}/attempt/{attempt}`.
 */
object CdzResultUrl {

    private val PATH = Regex("^/exam/challenge/([0-9]+)/attempt/([0-9]+)/?$")

    fun parse(url: String?): CdzAttemptRef? {
        if (url.isNullOrBlank()) return null
        val parsed = ParsedUrl.parse(url)
        if (!parsed.scheme.equals("https", ignoreCase = true)) return null
        if (parsed.host.contains('@')) return null
        val hostPart = parsed.host.substringBefore(':')
        val portPart = parsed.host.substringAfter(':', "")
        if (!hostPart.equals("uchebnik.mos.ru", ignoreCase = true)) return null
        if (portPart.isNotEmpty() && portPart != "443") return null
        val match = PATH.find(parsed.path) ?: return null
        val challenge = match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
        val attempt = match.groupValues.getOrNull(2)?.toLongOrNull()?.takeIf { it > 0L } ?: return null
        return CdzAttemptRef(challenge = challenge, attempt = attempt)
    }

    fun isResultUrl(url: String?): Boolean = parse(url) != null
}
