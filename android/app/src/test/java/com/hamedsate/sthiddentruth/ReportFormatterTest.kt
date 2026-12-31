package com.hamedsate.sthiddentruth

import org.junit.Assert.assertTrue
import org.junit.Test

class ReportFormatterTest {
    @Test
    fun createsEnglishReportWithExplicitLimitations() {
        val report = TruthAnalyzer.analyze("The engine is active. The engine is not active.")
        val formatted = ReportFormatter.toPlainText(report, persian = false)

        assertTrue(formatted.contains("Analysis Report"))
        assertTrue(formatted.contains("Potential claims"))
        assertTrue(formatted.contains("does not verify claims"))
        assertTrue(formatted.contains("extracted sentence excerpts may reproduce"))
    }

    @Test
    fun includesEvidenceSignalsAndSentenceLocationsInEnglishReport() {
        val report = TruthAnalyzer.analyze(
            "Everyone always agrees. This policy causes changes. According to the report, 25 users responded."
        )
        val formatted = ReportFormatter.toPlainText(report, persian = false)

        assertTrue(formatted.contains("Absolute-language signals"))
        assertTrue(formatted.contains("Causal-language signals"))
        assertTrue(formatted.contains("Source-attribution signals"))
        assertTrue(formatted.contains("Statements containing numbers"))
        assertTrue(formatted.contains("[1]"))
        assertTrue(formatted.contains("Sentence 3"))
    }

    @Test
    fun includesRetrievedEvidenceLinksInExportedReport() {
        val report = TruthAnalyzer.analyze("The engine is active today.")
        val sources = listOf(
            EvidenceSource(
                title = "Independent research",
                url = "https://example.org/research",
                snippet = "A supporting excerpt.",
                domain = "example.org",
                publishedAt = "2026-12-20",
                provider = "Brave Search"
            )
        )
        val formatted = ReportFormatter.toPlainText(
            report,
            persian = false,
            evidenceSources = sources,
            evidenceQuery = "The engine is active today"
        )

        assertTrue(formatted.contains("Retrieved sources"))
        assertTrue(formatted.contains("Claim searched: The engine is active today"))
        assertTrue(formatted.contains("Page date: 2026-12-20"))
        assertTrue(formatted.contains("Independent research"))
        assertTrue(formatted.contains("Brave Search"))
        assertTrue(formatted.contains("https://example.org/research"))
        assertTrue(formatted.contains("not proof"))
    }

    @Test
    fun exportsUserAssignedEvidenceAssessmentWithoutCallingItAnAutomatedVerdict() {
        val report = TruthAnalyzer.analyze("The engine is active today.")
        val source = EvidenceSource(
            title = "Independent research",
            url = "https://example.org/research",
            snippet = "A supporting excerpt.",
            domain = "example.org",
            publishedAt = "2026-12-20",
            provider = "Brave Search"
        )
        val formatted = ReportFormatter.toPlainText(
            report,
            persian = false,
            evidenceSources = listOf(source),
            evidenceAssessments = mapOf(source.url to "supports")
        )

        assertTrue(formatted.contains("User-assigned review: 1 supporting, 0 opposing, 0 context"))
        assertTrue(formatted.contains("User assessment: Supports the claim"))
        assertTrue(formatted.contains("search result is not proof"))
        assertTrue(formatted.contains("Independent research"))
    }

    @Test
    fun createsPersianReport() {
        val report = TruthAnalyzer.analyze("تهران پایتخت ایران است. تهران پایتخت ایران نیست.")
        val formatted = ReportFormatter.toPlainText(report, persian = true)

        assertTrue(formatted.contains("گزارش موتور"))
        assertTrue(formatted.contains("واژه‌ها"))
        assertTrue(formatted.contains("بررسی انسانی"))
        assertTrue(formatted.contains("جمله‌های استخراج‌شده ممکن است بخشی یا تمام یک ورودی کوتاه را بازتاب دهند"))
    }
}
