package ru.ratcraft.meshyou.plugin

import kotlin.math.max

/** Находка статического сканера кода плагина (§17.4). */
data class ScanFinding(val level: CheckLevel, val reason: String)

/**
 * Проверка JS-кода пакета без исполнения: запрещённые API, признаки
 * обфускации и `openUrl` на URL вне `runtime.links`.
 */
object PluginStaticScanner {

    private val FORBIDDEN_TOKENS = listOf(
        "eval(",
        "new Function",
        "Function(",
        "fetch(",
        "XMLHttpRequest",
        "WebSocket(",
        "import(",
        "process.",
        "require('fs')",
        "require(\"fs\")"
    )

    private val OPEN_URL_CALL = Regex("""openUrl\s*\(\s*([^)]*)\)""")
    private val STRING_LITERAL = Regex("""^["']([^"']+)["']$""")
    private val LONG_HEX = Regex("""[0-9a-fA-F]{512,}""")
    private val LONG_BASE64 = Regex("""[A-Za-z0-9+/]{2048,}={0,2}""")
    private const val MAX_LINE_LENGTH = 20_000

    fun scan(files: Map<String, String>, links: List<String>): List<ScanFinding> {
        val findings = mutableListOf<ScanFinding>()
        for ((name, content) in files) {
            FORBIDDEN_TOKENS.forEach { token ->
                if (content.contains(token)) {
                    findings += ScanFinding(CheckLevel.BLOCK, "$name использует $token")
                }
            }
            if (content.lines().any { it.length > MAX_LINE_LENGTH }) {
                findings += ScanFinding(CheckLevel.BLOCK, "$name: строка длиннее $MAX_LINE_LENGTH символов")
            }
            if (LONG_HEX.containsMatchIn(content) || LONG_BASE64.containsMatchIn(content)) {
                findings += ScanFinding(CheckLevel.BLOCK, "$name: похоже на упакованный/обфусцированный код")
            }
            for (match in OPEN_URL_CALL.findAll(content)) {
                val argument = match.groupValues[1].trim()
                val literal = STRING_LITERAL.find(argument)?.groupValues?.get(1)
                when {
                    literal == null -> findings += ScanFinding(
                        CheckLevel.BLOCK,
                        "$name: openUrl с вычисляемым адресом запрещён"
                    )
                    literal !in links -> findings += ScanFinding(
                        CheckLevel.BLOCK,
                        "$name: openUrl на незадекларированный URL $literal"
                    )
                }
            }
        }
        return findings
    }

    fun blocking(findings: List<ScanFinding>): List<ScanFinding> =
        findings.filter { it.level == CheckLevel.BLOCK }

    /** Оценка сжатия архива: защита от zip-бомб. */
    fun isSuspiciousCompression(compressedBytes: Long, uncompressedBytes: Long): Boolean {
        if (uncompressedBytes <= 0 || compressedBytes <= 0) return false
        val ratio = max(1L, uncompressedBytes / compressedBytes)
        return ratio > 100 || uncompressedBytes > 20L * 1024 * 1024
    }
}
