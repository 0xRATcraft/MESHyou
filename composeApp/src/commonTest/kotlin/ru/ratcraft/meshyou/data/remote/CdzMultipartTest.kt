package ru.ratcraft.meshyou.data.remote

import kotlin.test.Test
import kotlin.test.assertTrue

class CdzMultipartTest {
    @Test
    fun buildAnswerMultipartBodyFormatsQuotedFormData() {
        val boundary = "----MeshBoundary1234"
        val json = """{"challenge_task_id":1,"answer":{"text":"Привет"}}"""
        val raw = buildAnswerMultipartBody(boundary, json).decodeToString()

        assertTrue(raw.startsWith("--$boundary\r\n"))
        assertTrue(raw.contains("Content-Disposition: form-data; name=\"request\"; filename=\"blob\"\r\n"))
        assertTrue(raw.contains("Content-Type: application/json\r\n\r\n$json\r\n"))
        assertTrue(raw.endsWith("--$boundary--\r\n"))
    }
}
