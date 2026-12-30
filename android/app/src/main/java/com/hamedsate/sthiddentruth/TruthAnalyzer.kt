package com.hamedsate.sthiddentruth

import java.text.Normalizer
import java.util.Locale

data class ContradictionCandidate(
    val first: String,
    val second: String,
    val overlap: Int,
    val sharedTerms: List<String>,
    val similarity: Double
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
    private val englishNegation = Regex(
        "\\b(?:not|never|no|cannot|can't|won't|isn't|aren't|wasn't|weren't|don't|doesn't|didn't)\\b",
        RegexOption.IGNORE_CASE
    )

    private val uncertaintyTerms = listOf(
        "maybe", "perhaps", "possibly", "probably", "might", "could", "allegedly",
        "apparently", "seems", "suggests", "unclear", "unknown", "it is possible",
        "احتمالا", "احتمالاً", "شاید", "ممکن", "احتمالی",
        "ظاهرا", "ظاهراً", "گفته می شود", "نامشخص", "شواهد"
    )

    private val claimCueTokens = setOf(
        "is", "are", "was", "were", "will", "can", "must", "has", "have", "not",
        "never", "است", "هست", "نیست", "نیستند", "بود", "بودند", "شد",
        "می‌شود", "خواهد", "باید", "هرگز", "همیشه", "دارند", "دارد", "داشت"
    )

    private val stopWords = setOf(
        "the", "a", "an", "and", "or", "but", "is", "are", "was", "were", "be",
        "been", "being", "to", "of", "in", "on", "at", "for", "from", "with",
        "by", "as", "it", "this", "that", "these", "those", "he", "she", "they",
        "we", "you", "i", "his", "her", "their", "our", "not", "no", "never",
        "یک", "و", "یا", "اما", "از", "به", "در", "با", "برای", "که", "این",
        "آن", "را", "است", "هست", "بود", "شد", "می", "شود", "خواهد", "باید",
        "اگر", "تا", "هرگز", "همیشه", "نیست", "نیستند"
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
            tokens.size >= 4 && (
                tokens.any { it in claimCueTokens || it.startsWith("نمی") } ||
                    englishNegation.containsMatchIn(sentence)
            )
        }.distinct()

        val phraseText = normalized.replace('\u200C', ' ')
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)
        val uncertainty = uncertaintyTerms.filter { term ->
            containsTerm(phraseText, term)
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
                '\u064A', '\u0649' -> result.append('\u06CC')
                '\u0643' -> result.append('\u06A9')
                '\u0640' -> Unit
                in '\u064B'..'\u065F' -> Unit
                '\u0670' -> Unit
                in '\u0660'..'\u0669' -> result.append(('0'.code + char.code - '\u0660'.code).toChar())
                in '\u06F0'..'\u06F9' -> result.append(('0'.code + char.code - '\u06F0'.code).toChar())
                '\u200E', '\u200F', '\u202A', '\u202B', '\u202C', '\u202D', '\u202E' -> Unit
                else -> result.append(char)
            }
        }
        return result.toString()
    }

    private fun containsTerm(text: String, term: String): Boolean {
        val isPersianOrArabic = term.any { it in '\u0600'..'\u06FF' }
        if (isPersianOrArabic) return text.contains(term.lowercase(Locale.ROOT))
        val pattern = "(?<![\\p{L}\\p{N}])" + Regex.escape(term) + "(?![\\p{L}\\p{N}])"
        return Regex(pattern, RegexOption.IGNORE_CASE).containsMatchIn(text)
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

                val shared = firstTokens.intersect(secondTokens).sorted()
                val overlap = shared.size
                val denominator = minOf(firstTokens.size, secondTokens.size)
                val similarity = if (denominator == 0) 0.0 else overlap.toDouble() / denominator
                if (overlap >= 2 && similarity >= 0.55) {
                    results += ContradictionCandidate(first, second, overlap, shared, similarity)
                }
            }
        }
        return results.take(10)
    }

    private fun polarity(sentence: String): Boolean {
        if (englishNegation.containsMatchIn(sentence)) return true
        return tokenize(sentence).any { token ->
            token in negationTokens || token.startsWith("نمی") || token.startsWith("نخواهد")
        }
    }

    private fun tokensForOverlap(sentence: String): Set<String> =
        tokenize(sentence).filter {
            it.length >= 3 &&
                it !in stopWords &&
                it !in negationTokens &&
                !it.startsWith("نمی") &&
                !it.startsWith("نخواهد")
        }.toSet()
}
