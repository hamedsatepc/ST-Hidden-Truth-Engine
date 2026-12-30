package com.hamedsate.sthiddentruth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun normalizesArabicYehAndPersianYeh() {
        val report = TruthAnalyzer.analyze("علي علی")
        assertEquals(2, report.wordCount)
        assertEquals("علی" to 2, report.repeatedConcepts.first())
    }

    @Test
    fun detectsPersianUncertaintyTermsIncludingZwnjPhrase() {
        val report = TruthAnalyzer.analyze("شاید این ادعا درست باشد. گفته می‌شود نتیجه قطعی نیست.")
        assertTrue(report.uncertaintyMarkers.contains("شاید"))
        assertTrue(report.uncertaintyMarkers.contains("گفته می شود"))
    }

    @Test
    fun detectsEnglishUncertaintyAsWholeWordOnly() {
        val report = TruthAnalyzer.analyze("The almightiness of this system is notable.")
        assertFalse(report.uncertaintyMarkers.contains("might"))
    }

    @Test
    fun findsPersianLexicalContradictionCandidateWithSharedTerms() {
        val report = TruthAnalyzer.analyze("تهران پایتخت ایران است. تهران پایتخت ایران نیست.")
        assertEquals(2, report.potentialClaims.size)
        assertEquals(1, report.contradictionCandidates.size)
        assertTrue(report.contradictionCandidates.first().overlap >= 2)
        assertTrue(report.contradictionCandidates.first().sharedTerms.contains("تهران"))
        assertEquals(1.0, report.contradictionCandidates.first().similarity, 0.0001)
    }

    @Test
    fun findsEnglishContractionNegationCandidate() {
        val report = TruthAnalyzer.analyze("The engine is active today. The engine isn't active today.")
        assertEquals(2, report.potentialClaims.size)
        assertEquals(1, report.contradictionCandidates.size)
    }

    @Test
    fun recognizesPersianZwnjVerbClaim() {
        val report = TruthAnalyzer.analyze("این دستگاه به‌صورت خودکار فعال می‌شود.")
        assertEquals(1, report.potentialClaims.size)
    }

    @Test
    fun recognizesSpacedPersianCompoundVerb() {
        val report = TruthAnalyzer.analyze("این دستگاه به صورت خودکار فعال می شود.")
        assertEquals(1, report.potentialClaims.size)
    }

    @Test
    fun rejectsPairsBelowJaccardOverlapThreshold() {
        val report = TruthAnalyzer.analyze(
            "The engine is active today. The engine is not active today under all operating conditions."
        )
        assertTrue(report.contradictionCandidates.isEmpty())
    }

    @Test
    fun doesNotFlagSamePolarityStatementsAsContradictions() {
        val report = TruthAnalyzer.analyze("تهران پایتخت ایران است. تهران شهر بزرگی است.")
        assertTrue(report.contradictionCandidates.isEmpty())
    }
}
