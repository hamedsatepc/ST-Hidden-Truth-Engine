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
    fun createsPersianReport() {
        val report = TruthAnalyzer.analyze("تهران پایتخت ایران است. تهران پایتخت ایران نیست.")
        val formatted = ReportFormatter.toPlainText(report, persian = true)

        assertTrue(formatted.contains("گزارش موتور"))
        assertTrue(formatted.contains("واژه‌ها"))
        assertTrue(formatted.contains("بررسی انسانی"))
    }
}
