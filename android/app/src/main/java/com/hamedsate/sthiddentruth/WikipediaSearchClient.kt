package com.hamedsate.sthiddentruth

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WikipediaSearchClient {
    private const val TIMEOUT_MS = 12_000
    private const val MAX_RESULTS = 6

    suspend fun search(
        query: String,
        language: String
    ): List<EvidenceSource> = withContext(Dispatchers.IO) {
        require(query.isNotBlank()) { "Search query is empty." }
        val wikiLanguage = if (language == "fa") "fa" else "en"
        val encoded = URLEncoder.encode(query.trim().take(300), "UTF-8")
        val url = URL(
            "https://" + wikiLanguage + ".wikipedia.org/w/api.php" +
                "?action=query&list=search&srsearch=$encoded&format=json&utf8=1&srlimit=$MAX_RESULTS"
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ST-Hidden-Truth-Engine/1.0 (text research app)")
        }
        try {
            val status = connection.responseCode
            val body = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw EvidenceSearchException("Wikipedia returned HTTP $status.", status)
            }
            parseResponse(body, wikiLanguage)
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseResponse(json: String, language: String): List<EvidenceSource> {
        val results = JSONObject(json)
            .optJSONObject("query")
            ?.optJSONArray("search")
            ?: return emptyList()
        val wikiLanguage = if (language == "fa") "fa" else "en"
        return buildList {
            for (index in 0 until minOf(results.length(), MAX_RESULTS)) {
                val item = results.optJSONObject(index) ?: continue
                val title = item.optString("title").trim()
                val pageId = item.optLong("pageid", -1L)
                if (title.isBlank() || pageId <= 0L) continue
                val snippet = item.optString("snippet")
                    .replace(Regex("<[^>]*>"), " ")
                    .replace("&amp;", "&")
                    .replace("&quot;", "\"")
                    .replace("&#39;", "'")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                add(
                    EvidenceSource(
                        title = title,
                        url = "https://" + wikiLanguage + ".wikipedia.org/?curid=$pageId",
                        snippet = snippet,
                        domain = wikiLanguage + ".wikipedia.org",
                        publishedAt = item.optString("timestamp"),
                        provider = if (wikiLanguage == "fa") "ویکی‌پدیای فارسی" else "Wikipedia"
                    )
                )
            }
        }
    }
}
