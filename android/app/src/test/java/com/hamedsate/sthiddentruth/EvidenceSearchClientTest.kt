package com.hamedsate.sthiddentruth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EvidenceSearchClientTest {
    @Test
    fun normalizesBraveQueryToDocumentedCharacterAndWordLimits() {
        val longQuery = (1..120).joinToString(" ") { "term$it" }
        val normalized = BraveSearchClient.normalizeQuery(longQuery)

        assertTrue(normalized.length <= 600)
        assertTrue(normalized.split(Regex("\\s+")).size <= 75)
        assertTrue(normalized.startsWith("term1"))
    }

    @Test
    fun doesNotCutOffTheLastWordWhenApplyingCharacterLimit() {
        val oversizedWord = "x".repeat(900)
        val normalized = BraveSearchClient.normalizeQuery(oversizedWord)

        assertEquals(600, normalized.length)
        assertTrue(normalized.all { it == 'x' })
    }

    @Test
    fun trimsWhitespaceFromShortBraveQueries() {
        assertEquals(
            "the engine is active",
            BraveSearchClient.normalizeQuery("  the engine is active  ")
        )
    }

    @Test
    fun parsesBraveResultsWithSourceMetadata() {
        val json = """
            {
              "web": {
                "results": [
                  {
                    "title": "Official research report",
                    "url": "https://example.org/research",
                    "description": "A short source excerpt.",
                    "page_age": "2026-12-20",
                    "profile": { "long_name": "Example Research" }
                  }
                ]
              }
            }
        """.trimIndent()

        val result = BraveSearchClient.parseResponse(json)

        assertEquals(1, result.size)
        assertEquals("Official research report", result[0].title)
        assertEquals("https://example.org/research", result[0].url)
        assertEquals("Example Research", result[0].domain)
        assertEquals("Brave Search", result[0].provider)
        assertEquals("2026-12-20", result[0].publishedAt)
    }

    @Test
    fun rejectsNonHttpsBraveResults() {
        val json = """
            {"web":{"results":[
              {"title":"Unsafe","url":"http://example.org","description":"Ignore"}
            ]}}
        """.trimIndent()

        assertTrue(BraveSearchClient.parseResponse(json).isEmpty())
    }

    @Test
    fun toleratesMissingBraveWebResults() {
        assertTrue(BraveSearchClient.parseResponse("""{"query":"test"}""").isEmpty())
    }

    @Test
    fun parsesWikipediaSearchAndStripsHighlightMarkup() {
        val json = """
            {
              "query": {
                "search": [
                  {
                    "title": "تهران",
                    "pageid": 123,
                    "timestamp": "2026-12-29T10:00:00Z",
                    "snippet": "<span class=\"searchmatch\">تهران</span> پایتخت ایران است."
                  }
                ]
              }
            }
        """.trimIndent()

        val result = WikipediaSearchClient.parseResponse(json, "fa")

        assertEquals(1, result.size)
        assertEquals("تهران", result[0].title)
        assertEquals("https://fa.wikipedia.org/?curid=123", result[0].url)
        assertEquals("fa.wikipedia.org", result[0].domain)
        assertEquals("ویکی‌پدیای فارسی", result[0].provider)
        assertEquals("2026-12-29T10:00:00Z", result[0].publishedAt)
        assertFalse(result[0].snippet.contains("<span"))
        assertTrue(result[0].snippet.contains("تهران"))
    }

    @Test
    fun skipsWikipediaEntriesWithoutValidPageIds() {
        val json = """
            {"query":{"search":[
              {"title":"Invalid","pageid":0,"snippet":"No valid page id"}
            ]}}
        """.trimIndent()

        assertTrue(WikipediaSearchClient.parseResponse(json, "en").isEmpty())
    }
}
