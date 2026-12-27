package com.example.caloriecounting.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

data class FoundProduct(
    val name: String,
    val kcalPer100g: Int,
    val code: String? = null
)

data class FoodSearchResult(
    val items: List<FoundProduct>,
    val onlineFailed: Boolean,
    val keyRejected: Boolean = false,
    val attribution: String? = null
)

data class BarcodeLookup(
    val product: FoundProduct?,
    val keyRejected: Boolean = false
)

object FoodLookup {
    private const val AGENT = "caloriecounting/2.10.0 (android; personal)"

    suspend fun byBarcode(code: String, apiKey: String = ""): BarcodeLookup = withContext(Dispatchers.IO) {
        val clean = code.filter(Char::isDigit)
        if (clean.isEmpty()) return@withContext BarcodeLookup(null)
        val page = foodBase("barcode/$clean", apiKey)
        page?.items?.firstOrNull()?.let { return@withContext BarcodeLookup(it) }
        val url = "https://world.openfoodfacts.org/api/v2/product/$clean.json" +
            "?fields=code,product_name,product_name_ru,nutriments"
        val root = getJson(url)
        val product = root?.takeIf { it.optInt("status") == 1 }?.let { parseProduct(it.optJSONObject("product")) }
        BarcodeLookup(product, keyRejected = page?.rejected == true && product == null)
    }

    suspend fun search(query: String, apiKey: String = ""): FoodSearchResult = withContext(Dispatchers.IO) {
        val local = CommonFoods.find(query)
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
        val page = foodBase("search?q=$encoded", apiKey)
        val url = "https://search.openfoodfacts.org/search?q=$encoded&page_size=20" +
            "&fields=code,product_name,product_name_ru,nutriments"
        val root = getJson(url)
        val remote = buildList {
            val hits = root?.optJSONArray("hits") ?: return@buildList
            for (index in 0 until hits.length()) {
                parseProduct(hits.optJSONObject(index))?.let { add(it) }
            }
        }
        val merged = (local + (page?.items.orEmpty()) + remote)
            .distinctBy { normalizeFoodQuery(it.name) }
            .take(8)
        FoodSearchResult(
            items = merged,
            onlineFailed = root == null && page?.items.isNullOrEmpty(),
            keyRejected = page?.rejected == true,
            attribution = page?.attribution
        )
    }

    private fun parseProduct(product: JSONObject?): FoundProduct? {
        if (product == null) return null
        val name = product.optString("product_name_ru").ifBlank {
            product.optString("product_name")
        }.trim()
        if (name.isBlank()) return null
        val nutriments = product.optJSONObject("nutriments") ?: return null
        val kcal = kcalPer100g(nutriments)
        if (kcal == null || kcal <= 0.0) return null
        val code = product.optString("code").ifBlank { null }
        return FoundProduct(name = name, kcalPer100g = kcal.roundToInt().coerceAtLeast(1), code = code)
    }

    private data class FoodBasePage(
        val items: List<FoundProduct>,
        val attribution: String?,
        val rejected: Boolean
    )

    private fun foodBase(path: String, apiKey: String): FoodBasePage? {
        val key = apiKey.trim()
        if (key.isEmpty()) return null
        val remote = open("https://food-bd.com/api/v1/$path", key) ?: return null
        if (remote.code == 401 || remote.code == 402) return FoodBasePage(emptyList(), null, rejected = true)
        val root = remote.body ?: return null
        val data = root.optJSONArray("data")
        val items = buildList {
            if (data == null) return@buildList
            for (index in 0 until data.length()) {
                val item = data.optJSONObject(index) ?: continue
                val name = item.optString("name").trim()
                val kcal = item.optJSONObject("per_100g")?.optDouble("kcal", Double.NaN) ?: Double.NaN
                if (name.isBlank() || kcal.isNaN() || kcal <= 0.0) continue
                val code = item.optString("barcode").ifBlank { null }
                add(FoundProduct(name = name, kcalPer100g = kcal.roundToInt().coerceAtLeast(1), code = code))
            }
        }
        val attribution = root.optJSONObject("meta")?.optString("attribution")?.trim()?.ifBlank { null }
        return FoodBasePage(items, attribution, rejected = false)
    }

    private data class Remote(val code: Int, val body: JSONObject?)

    private fun open(url: String, apiKey: String? = null): Remote? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", AGENT)
            setRequestProperty("Accept", "application/json")
            if (!apiKey.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $apiKey")
        }
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }?.let { text ->
                runCatching { JSONObject(text) }.getOrNull()
            }
            Remote(code, body)
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun getJson(url: String): JSONObject? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (connection.responseCode !in 200..299) {
                null
            } else {
                JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}

private fun kcalPer100g(nutriments: JSONObject): Double? {
    val direct = nutriments.optDouble("energy-kcal_100g", Double.NaN)
    if (!direct.isNaN() && direct > 0.0) return direct
    val kilojoules = nutriments.optDouble("energy-kj_100g", Double.NaN)
        .takeUnless { it.isNaN() }
        ?: nutriments.optDouble("energy_100g", Double.NaN)
    if (!kilojoules.isNaN() && kilojoules > 0.0) return kilojoules / 4.184
    return null
}

fun portionKcal(kcalPer100g: Int, grams: Int): Int =
    (kcalPer100g * grams / 100.0).roundToInt().coerceAtLeast(1)
