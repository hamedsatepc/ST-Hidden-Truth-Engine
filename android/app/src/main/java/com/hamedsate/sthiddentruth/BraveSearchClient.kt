package com.hamedsate.sthiddentruth

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object BraveSearchClient {
    private const val ENDPOINT = "https://api.search.brave.com/res/v1/web/search"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 18_000
    private const val MAX_RESULTS = 8

    suspend fun search(
        query: String,
        apiKey: String,
        language: String
    ): List<EvidenceSource> = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "Search query is empty." }
        require(apiKey.isNotBlank()) { "Add your Brave Search API key in Settings." }

        val safeQuery = normalizeQuery(query)
        val searchLanguage = if (language == "fa") "fa" else "en"
        val uiLanguage = if (searchLanguage == "fa") "fa-IR" else "en-US"
        val url = URL(
            ENDPOINT +
                "?q=" + URLEncoder.encode(safeQuery, "UTF-8") +
                "&count=$MAX_RESULTS&country=ALL" +
                "&search_lang=$searchLanguage&ui_lang=$uiLanguage"
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Subscription-Token", apiKey.trim())
            setRequestProperty("User-Agent", "ST-Hidden-Truth-Engine/1.0")
        }

        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("detail").orEmpty()
                }.getOrDefault("")
                val message = when (status) {
                    401, 403 -> "Brave rejected the API key. Check your key and subscription."
                    429 -> "Brave search quota or rate limit was reached."
                    else -> detail.ifBlank { "Search service returned HTTP $status." }
                }
                throw EvidenceSearchException(message, status)
            }
            parseResponse(body)
        } finally {
            connection.disconnect()
        }
    }

    internal fun normalizeQuery(query: String): String {
        val result = StringBuilder()
        val words = query.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        for (word in words.take(75)) {
            if (result.isEmpty() && word.length > 600) {
                return word.take(600)
            }
            val extraLength = word.length + if (result.isEmpty()) 0 else 1
            if (result.length + extraLength > 600) break
            if (result.isNotEmpty()) result.append(' ')
            result.append(word)
        }
        return result.toString()
    }

    internal fun parseResponse(json: String): List<EvidenceSource> {
        val web = JSONObject(json).optJSONObject("web") ?: return emptyList()
        val results = web.optJSONArray("results") ?: return emptyList()
        return buildList {
            for (index in 0 until minOf(results.length(), MAX_RESULTS)) {
                val item = results.optJSONObject(index) ?: continue
                val link = item.optString("url").trim()
                val uri = runCatching { URI(link) }.getOrNull()
                if (uri?.scheme != "https" || uri.host.isNullOrBlank() || uri.userInfo != null) continue
                val profile = item.optJSONObject("profile")
                val domain = profile?.optString("long_name")
                    ?.takeIf { it.isNotBlank() }
                    ?: uri?.host.orEmpty()
                val title = item.optString("title").trim().ifBlank { domain }
                val snippet = item.optString("description").trim()
                if (title.isBlank() && snippet.isBlank()) continue

                add(
                    EvidenceSource(
                        title = title,
                        url = link,
                        snippet = snippet,
                        domain = domain,
                        publishedAt = item.optString("page_age").ifBlank {
                            item.optString("age")
                        },
                        provider = "Brave Search"
                    )
                )
            }
        }
    }
}

class EvidenceSearchException(
    message: String,
    val httpStatus: Int? = null
) : Exception(message)
