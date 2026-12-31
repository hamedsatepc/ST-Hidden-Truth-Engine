package com.hamedsate.sthiddentruth

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportJsonFormatterTest {
    @Test
    fun exportsVersionedStructuredAnalysisAndLimitations() {
        val report = TruthAnalyzer.analyze("Everyone always agrees. According to the report, 25 users responded.")
        val json = JSONObject(ReportJsonFormatter.toJson(report, generatedAt = 1234L))

        assertEquals("1.0", json.getString("schemaVersion"))
        assertEquals("ST Hidden Truth Engine", json.getString("product"))
        assertEquals(1234L, json.getLong("generatedAt"))
        assertEquals(report.wordCount, json.getJSONObject("metrics").getInt("wordCount"))
        assertTrue(json.getJSONArray("potentialClaims").length() > 0)
        assertTrue(json.getJSONArray("absoluteLanguageSignals").length() > 0)
        assertTrue(json.getJSONArray("numericStatements").length() > 0)
        assertTrue(json.getJSONArray("limitations").getString(0).contains("does not verify"))
        assertTrue(json.getJSONObject("investigationGraph").has("nodes"))
        assertTrue(json.getJSONObject("investigationGraph").has("edges"))
    }

    @Test
    fun privacyNoticeWarnsThatSentenceExcerptsCanReproduceShortInputs() {
        val originalSentence = "According to the report, 25 users responded."
        val report = TruthAnalyzer.analyze(originalSentence)
        val json = JSONObject(ReportJsonFormatter.toJson(report))

        assertFalse(json.has("originalText"))
        assertEquals(
            originalSentence,
            json.getJSONArray("numericStatements").getJSONObject(0).getString("sentence")
        )
        assertTrue(json.getString("privacyNotice").contains("part or all of a short input"))
    }

    @Test
    fun exportsEvidenceAndUserAssessmentWithoutDedicatedRawInputField() {
        val report = TruthAnalyzer.analyze("A blue notebook rests beside the quiet window.")
        val source = EvidenceSource(
            title = "Independent research",
            url = "https://example.org/research",
            snippet = "A source excerpt",
            domain = "example.org",
            publishedAt = "2026-12-20",
            provider = "Wikipedia"
        )
        val json = JSONObject(
            ReportJsonFormatter.toJson(
                report,
                evidenceSources = listOf(source),
                evidenceAssessments = mapOf(source.url to "supports"),
                evidenceQuery = "Selected claim",
                generatedAt = 1L
            )
        )
        val evidence = json.getJSONObject("evidence")
        val exportedSource = evidence.getJSONArray("sources").getJSONObject(0)

        assertEquals("Selected claim", evidence.getString("query"))
        assertEquals("supports", exportedSource.getString("userAssessment"))
        assertEquals(source.url, exportedSource.getString("url"))
        assertFalse(json.has("originalText"))
        assertTrue(evidence.getString("assessmentNotice").contains("user-assigned"))
        val graphEdge = json.getJSONObject("investigationGraph")
            .getJSONArray("edges").getJSONObject(0)
        assertEquals("user_assessed_supports", graphEdge.getString("relation"))
        assertTrue(graphEdge.getBoolean("userAssigned"))
    }
}
