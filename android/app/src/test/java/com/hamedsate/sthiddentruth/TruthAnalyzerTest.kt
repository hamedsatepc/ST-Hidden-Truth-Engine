package com.hamedsate.sthiddentruth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TruthAnalyzerTest {
    @Test
    fun blankInputReturnsEmptyReport() {
        val report = TruthAnalyzer.analyze(" \n\t ")
        assertEquals(0, report.wordCount)
        assertEquals(0, report.sentenceCount)
        assertTrue(report.potentialClaims.isEmpty())
        assertTrue(report.contradictionCandidates.isEmpty())
    }

    @Test
    fun countsPersianWordsAndKeepsZeroWidthNonJoinerInsideWord() {
        val report = TruthAnalyzer.analyze("می‌رود. این")
        assertEquals(2, report.wordCount)
        assertEquals(2, report.sentenceCount)
    }

    @Test
    fun normalizesArabicKafAndPersianKafForRepeatedConcepts() {
        val report = TruthAnalyzer.analyze("كلمه کلمه")
        assertEquals(2, report.wordCount)
        assertEquals("کلمه" to 2, report.repeatedConcepts.first())
    }

    @Test
    fun detectsPersianUncertaintyTerms() {
        val report = TruthAnalyzer.analyze("شاید این ادعا درست باشد. The result is perhaps uncertain.")
        assertTrue(report.uncertaintyMarkers.contains("شاید"))
        assertTrue(report.uncertaintyMarkers.contains("perhaps"))
    }

    @Test
    fun findsPersianLexicalContradictionCandidate() {
        val report = TruthAnalyzer.analyze("تهران پایتخت ایران است. تهران پایتخت ایران نیست.")
        assertEquals(2, report.potentialClaims.size)
        assertEquals(1, report.contradictionCandidates.size)
        assertTrue(report.contradictionCandidates.first().overlap >= 2)
    }

    @Test
    fun doesNotFlagSamePolarityStatementsAsContradictions() {
        val report = TruthAnalyzer.analyze("تهران پایتخت ایران است. تهران شهر بزرگی است.")
        assertTrue(report.contradictionCandidates.isEmpty())
    }
}
