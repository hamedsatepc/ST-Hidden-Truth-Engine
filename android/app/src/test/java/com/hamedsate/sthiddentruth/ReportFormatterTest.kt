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
    fun createsPersianReport() {
        val report = TruthAnalyzer.analyze("تهران پایتخت ایران است. تهران پایتخت ایران نیست.")
        val formatted = ReportFormatter.toPlainText(report, persian = true)

        assertTrue(formatted.contains("گزارش موتور"))
        assertTrue(formatted.contains("واژه‌ها"))
        assertTrue(formatted.contains("بررسی انسانی"))
    }
}
