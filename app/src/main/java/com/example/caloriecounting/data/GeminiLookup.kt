package com.example.caloriecounting.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class GeminiAnswer(
    val product: FoundProduct? = null,
    val keyMissing: Boolean = false,
    val keyRejected: Boolean = false,
    val failed: Boolean = false
)

object GeminiLookup {
    private const val MODEL = "gemini-3.5-flash-lite"
    private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/interactions"
    private const val AGENT = "caloriecounting/2.10.0 (android; personal)"

    suspend fun ask(code: String, apiKey: String): GeminiAnswer = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        val clean = code.filter(Char::isDigit)
        if (clean.isEmpty()) return@withContext GeminiAnswer(failed = true)
        if (key.isEmpty()) return@withContext GeminiAnswer(keyMissing = true)
        val knownName = catalogName(clean)
        val prompt = if (knownName == null) {
            """
                Штрихкод: $clean.
                Короткое название по-русски и калорийность на 100 г или 100 мл.
            """.trimIndent()
        } else {
            """
                Товар: $knownName.
                Короткое название по-русски и калорийность на 100 г или 100 мл.
            """.trimIndent()
        }
        val created = post(key, prompt) ?: return@withContext GeminiAnswer(failed = true)
        if (created.rejected) return@withContext GeminiAnswer(keyRejected = true)
        val first = created.body ?: return@withContext GeminiAnswer(failed = true)
        val ready = waitUntilDone(key, first) ?: return@withContext GeminiAnswer(failed = true)
        if (ready.optString("status").lowercase() == "failed") return@withContext GeminiAnswer(failed = true)
        parseText(outputText(ready), clean)
    }

    private suspend fun post(key: String, prompt: String): Remote? {
        val schema = JSONObject()
            .put("type", "object")
            .put(
                "properties",
                JSONObject()
                    .put("name", JSONObject().put("type", "string"))
                    .put("kcalPer100g", JSONObject().put("type", "integer"))
            )
            .put("required", JSONArray().put("name").put("kcalPer100g"))
        val payload = JSONObject()
            .put("model", MODEL)
            .put("input", prompt)
            .put("generation_config", JSONObject().put("thinking_level", "minimal"))
            .put(
                "response_format",
                JSONObject()
                    .put("type", "text")
                    .put("mime_type", "application/json")
                    .put("schema", schema)
            )
            .toString()
        val first = request("POST", ENDPOINT, key, payload) ?: return null
        if (!first.limited) return first
        delay(first.retryAfterMs)
        return request("POST", ENDPOINT, key, payload)
    }

    private fun catalogName(code: String): String? {
        val url = "https://barcode-list.ru/barcode/RU/barcode-$code/%D0%9F%D0%BE%D0%B8%D1%81%D0%BA.htm"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", AGENT)
            setRequestProperty("Accept", "text/html")
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            val html = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val title = Regex("(?is)<title>(.*?)</title>").find(html)?.groupValues?.get(1)?.trim().orEmpty()
            val name = title
                .substringBefore(" - Штрих-код")
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replace("&#39;", "'")
                .trim()
            if (name.length < 3 || name.startsWith("Поиск") || !title.contains(code)) null else name.take(80)
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun waitUntilDone(key: String, start: JSONObject): JSONObject? {
        var current = start
        val id = current.optString("id")
        var tries = 0
        while (current.optString("status").lowercase() !in setOf("", "completed", "failed", "incomplete") && id.isNotBlank() && tries < 25) {
            delay(1000)
            val next = request("GET", "$ENDPOINT/$id", key, null) ?: return null
            if (next.rejected || next.body == null) return null
            current = next.body
            tries++
        }
        return current
    }

    private fun outputText(root: JSONObject): String {
        val direct = root.optString("output_text")
        if (direct.isNotBlank()) return direct
        val fromSteps = textsFrom(root.optJSONArray("steps"))
        if (fromSteps.isNotBlank()) return fromSteps
        return textsFrom(root.optJSONArray("outputs"))
    }

    private fun textsFrom(steps: JSONArray?): String {
        if (steps == null) return ""
        return buildString {
            for (index in 0 until steps.length()) {
                val step = steps.optJSONObject(index) ?: continue
                val stepType = step.optString("type")
                if (stepType.isNotBlank() && stepType != "model_output") continue
                val content = step.optJSONArray("content") ?: continue
                for (itemIndex in 0 until content.length()) {
                    val item = content.optJSONObject(itemIndex) ?: continue
                    val itemType = item.optString("type")
                    if (itemType == "thought" || itemType == "thinking") continue
                    val text = item.optString("text")
                    if (text.isNotBlank()) append(text)
                }
            }
        }
    }

    private fun parseText(rawText: String, code: String): GeminiAnswer {
        val raw = rawText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
            .let { text ->
                val start = text.indexOf('{')
                val end = text.lastIndexOf('}')
                if (start >= 0 && end > start) text.substring(start, end + 1) else text
            }
        val answer = try {
            JSONObject(raw)
        } catch (_: Exception) {
            return GeminiAnswer(failed = true)
        }
        val name = answer.optString("name").trim()
        val kcal = answer.optInt("kcalPer100g", -1)
        if (name.isBlank() || kcal !in 1..900) return GeminiAnswer()
        return GeminiAnswer(product = FoundProduct(name = name, kcalPer100g = kcal, code = code))
    }

    private data class Remote(
        val body: JSONObject?,
        val rejected: Boolean,
        val limited: Boolean = false,
        val retryAfterMs: Long = 0
    )

    private fun request(method: String, url: String, apiKey: String, payload: String?): Remote? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20_000
            readTimeout = 30_000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", apiKey)
            if (payload != null) {
                doOutput = true
            }
        }
        return try {
            if (payload != null) {
                connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            when {
                status == 401 || status == 403 || text.contains("API key not valid") -> Remote(null, rejected = true)
                status == 429 -> {
                    val seconds = connection.getHeaderFieldInt("Retry-After", 8).coerceIn(1, 15)
                    Remote(null, rejected = false, limited = true, retryAfterMs = seconds * 1000L)
                }
                status !in 200..299 -> null
                else -> Remote(JSONObject(text), rejected = false)
            }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
