package com.hamedsate.sthiddentruth

import java.text.Normalizer
import java.util.Locale

data class ContradictionCandidate(
    val first: String,
    val second: String,
    val overlap: Int
)

data class AnalysisReport(
    val wordCount: Int,
    val sentenceCount: Int,
    val potentialClaims: List<String>,
    val uncertaintyMarkers: List<String>,
    val repeatedConcepts: List<Pair<String, Int>>,
    val contradictionCandidates: List<ContradictionCandidate>
)

/**
 * Lightweight, deterministic, on-device text signals.
 *
 * This is deliberately not a fact checker: lexical overlap and negation are
 * only review cues and cannot establish a logical contradiction.
 */
object TruthAnalyzer {
    private val sentenceSplit = Regex("(?<=[.!?؟؛。])\\s+|\\n+")
    private val wordsRegex = Regex("[\\p{L}\\p{N}]+(?:\\x{200C}[\\p{L}\\p{N}]+)*")

    private val uncertaintyTerms = listOf(
        "maybe", "perhaps", "possibly", "probably", "might", "could", "allegedly",
        "apparently", "seems", "suggests", "unclear", "unknown",
        "احتمالا", "احتمالاً", "شاید", "ممکن", "احتمالی",
        "ظاهرا", "ظاهراً", "گفته می شود", "نامشخص", "شواهد"
    )

    private val claimCueTokens = setOf(
        "is", "are", "was", "were", "will", "can", "must", "has", "have", "not",
        "never", "است", "هست", "نیست", "نیستند", "بود", "بودند", "شد",
        "می شود", "خواهد", "باید", "هرگز", "همیشه"
    )

    private val stopWords = setOf(
        "the", "a", "an", "and", "or", "but", "is", "are", "was", "were", "be",
        "been", "being", "to", "of", "in", "on", "at", "for", "from", "with",
        "by", "as", "it", "this", "that", "these", "those", "he", "she", "they",
        "we", "you", "i", "his", "her", "their", "our", "not", "no", "never",
        "یک", "و", "یا", "اما", "از", "به", "در", "با", "برای", "که", "این",
        "آن", "را", "است", "هست", "بود", "شد", "می", "شود", "خواهد", "باید",
        "اگر", "تا", "هرگز", "همیشه"
    )

    private val negationTokens = setOf(
        "not", "never", "no", "cannot", "نیست", "نیستند", "نبود", "نبودند",
        "نشد", "نشدند", "نه", "هرگز", "نخواهد"
    )

    fun analyze(input: String): AnalysisReport {
        val normalized = normalize(input).trim()
        if (normalized.isEmpty()) {
            return AnalysisReport(0, 0, emptyList(), emptyList(), emptyList(), emptyList())
        }

        val sentences = sentenceSplit.split(normalized)
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val words = wordsRegex.findAll(normalized)
            .map { it.value.lowercase(Locale.ROOT) }
            .toList()

        val claims = sentences.filter { sentence ->
            val tokens = tokenize(sentence)
            tokens.size >= 4 && tokens.any { it in claimCueTokens }
        }.distinct()

        val phraseText = normalized.replace('\u200C', ' ')
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)
        val uncertainty = uncertaintyTerms.filter { term ->
            phraseText.contains(term.lowercase(Locale.ROOT))
        }.distinct()

        val concepts = words
            .filter { it.length >= 3 && it !in stopWords && it !in negationTokens }
            .groupingBy { it }
            .eachCount()
            .filter { it.value > 1 }
            .toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
            .take(8)

        return AnalysisReport(
            wordCount = words.size,
            sentenceCount = sentences.size,
            potentialClaims = claims.take(20),
            uncertaintyMarkers = uncertainty,
            repeatedConcepts = concepts,
            contradictionCandidates = findContradictions(claims)
        )
    }

    /**
     * Canonicalizes common Arabic/Persian character variants while preserving
     * ZWNJ inside words (for example, می‌رود).
     */
    private fun normalize(input: String): String {
        val source = Normalizer.normalize(input, Normalizer.Form.NFKC)
        val result = StringBuilder(source.length)
        for (char in source) {
            when (char) {
                '\u064A', '\u0649' -> result.append('\u06CC') // Arabic yeh -> Persian yeh
                '\u0643' -> result.append('\u06A9')           // Arabic kaf -> Persian kaf
                '\u0640' -> Unit                              // tatweel
                in '\u064B'..'\u065F' -> Unit                 // Arabic diacritics
                '\u0670' -> Unit
                in '\u0660'..'\u0669' -> result.append(('0'.code + char.code - '\u0660'.code).toChar())
                in '\u06F0'..'\u06F9' -> result.append(('0'.code + char.code - '\u06F0'.code).toChar())
                '\u200E', '\u200F', '\u202A', '\u202B', '\u202C', '\u202D', '\u202E' -> Unit
                else -> result.append(char)
            }
        }
        return result.toString()
    }

    private fun tokenize(sentence: String): List<String> =
        wordsRegex.findAll(sentence.lowercase(Locale.ROOT))
            .map { it.value }
            .toList()

    private fun findContradictions(claims: List<String>): List<ContradictionCandidate> {
        val results = mutableListOf<ContradictionCandidate>()
        for (i in claims.indices) {
            for (j in i + 1 until claims.size) {
                val first = claims[i]
                val second = claims[j]
                if (polarity(first) == polarity(second)) continue

                val firstTokens = tokensForOverlap(first)
                val secondTokens = tokensForOverlap(second)
                if (firstTokens.isEmpty() || secondTokens.isEmpty()) continue

                val overlap = firstTokens.intersect(secondTokens).size
                val ratio = overlap.toDouble() / minOf(firstTokens.size, secondTokens.size)
                if (overlap >= 2 && ratio >= 0.55) {
                    results += ContradictionCandidate(first, second, overlap)
                }
            }
        }
        return results.take(10)
    }

    private fun polarity(sentence: String): Boolean {
        val tokens = tokenize(sentence)
        return tokens.any { token ->
            token in negationTokens || token.startsWith("نمی") || token.startsWith("نخواهد")
        }
    }

    private fun tokensForOverlap(sentence: String): Set<String> =
        tokenize(sentence)
            .filter {
                it.length >= 3 &&
                    it !in stopWords &&
                    it !in negationTokens &&
                    !it.startsWith("نمی") &&
                    !it.startsWith("نخواهد")
            }
            .toSet()
}
