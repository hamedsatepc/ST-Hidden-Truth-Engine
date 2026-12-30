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

data class TextSignal(
    val sentenceIndex: Int,
    val sentence: String,
    val matchedTerms: List<String>
)

data class NumericStatement(
    val sentenceIndex: Int,
    val sentence: String,
    val numbers: List<String>
)

data class SentenceSimilarityCandidate(
    val firstIndex: Int,
    val secondIndex: Int,
    val first: String,
    val second: String,
    val sharedTerms: List<String>,
    val similarity: Double
)

data class AnalysisReport(
    val wordCount: Int,
    val sentenceCount: Int,
    val paragraphCount: Int,
    val averageWordsPerSentence: Double,
    val potentialClaims: List<String>,
    val uncertaintyMarkers: List<String>,
    val repeatedConcepts: List<Pair<String, Int>>,
    val contradictionCandidates: List<ContradictionCandidate>,
    val absoluteLanguageSignals: List<TextSignal>,
    val causalSignals: List<TextSignal>,
    val attributionSignals: List<TextSignal>,
    val numericStatements: List<NumericStatement>,
    val similarSentenceCandidates: List<SentenceSimilarityCandidate>
)

/**
 * Deterministic, explainable, on-device text signals.
 *
 * The analyzer highlights passages for human review. It does not establish
 * truth, infer intent, or verify statements against external evidence.
 */
object TruthAnalyzer {
    private val sentenceSplit = Regex("(?<=[.!?؟؛。])\\s+|\\n+")
    private val wordsRegex = Regex("[\\p{L}\\p{N}]+(?:\\x{200C}[\\p{L}\\p{N}]+)*")
    private val numberRegex = Regex("(?<![\\p{L}])\\d+(?:[.,:/-]\\d+)*(?:\\s*[٪%])?")
    private val englishNegation = Regex(
        "\\b(?:not|never|no|cannot|can't|won't|isn't|aren't|wasn't|weren't|don't|doesn't|didn't)\\b",
        RegexOption.IGNORE_CASE
    )

    private val uncertaintyTerms = listOf(
        "maybe", "perhaps", "possibly", "probably", "might", "could", "allegedly",
        "apparently", "seems", "suggests", "unclear", "unknown", "it is possible", "should",
        "احتمالا", "احتمالاً", "شاید", "ممکن", "ممکن است", "احتمالی",
        "ظاهرا", "ظاهراً", "گفته می شود", "نامشخص", "بعید است", "به نظر می رسد"
    )

    private val absoluteTerms = listOf(
        "always", "never", "everyone", "everybody", "all", "none", "no one",
        "impossible", "guaranteed", "certainly", "undoubtedly", "without exception",
        "همیشه", "هرگز", "همگان", "همه", "تمام", "هیچ کس", "هیچ‌کس",
        "قطعا", "قطعاً", "مطلقا", "مطلقاً", "تضمین", "بدون استثنا", "بی شک", "بی‌شک"
    )

    private val causalTerms = listOf(
        "because", "therefore", "thus", "hence", "causes", "caused", "leads to",
        "results in", "due to", "as a result", "consequently", "since",
        "زیرا", "چون", "بنابراین", "در نتیجه", "به همین دلیل", "باعث",
        "منجر به", "ناشی از", "به علت", "در اثر"
    )

    private val attributionTerms = listOf(
        "according to", "reported by", "the source", "sources say", "study found",
        "research shows", "data shows", "witness said", "officials said", "cited",
        "طبق", "بر اساس", "به گفته", "گزارش", "منبع", "منابع", "پژوهش",
        "مطالعه", "داده ها", "داده‌ها", "شاهد", "اعلام کرد", "ادعا کرد"
    )

    private val claimCueTokens = setOf(
        "is", "are", "was", "were", "will", "can", "must", "has", "have", "not",
        "never", "proves", "shows", "causes", "always", "all", "none", "است", "هست",
        "نیست", "نیستند", "بود", "بودند", "شد", "می‌شود", "شود", "خواهد", "باید",
        "هرگز", "همیشه", "دارند", "دارد", "داشت"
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
            return AnalysisReport(
                0, 0, 0, 0.0, emptyList(), emptyList(), emptyList(), emptyList(),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            )
        }

        val sentences = sentenceSplit.split(normalized)
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val words = wordsRegex.findAll(normalized)
            .map { it.value.lowercase(Locale.ROOT) }
            .toList()
        val paragraphCount = normalized.split(Regex("\\n\\s*\\n+"))
            .count { it.isNotBlank() }
            .coerceAtLeast(1)

        val claims = sentences.filter { sentence ->
            val tokens = tokenize(sentence)
            tokens.size >= 4 && (
                tokens.any { it in claimCueTokens || it.startsWith("نمی") } ||
                    englishNegation.containsMatchIn(sentence) ||
                    numberRegex.containsMatchIn(sentence)
                )
        }.distinct()

        val phraseText = normalized.replace('\u200C', ' ')
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)
        val uncertainty = uncertaintyTerms.filter { term ->
            containsTerm(phraseText, term)
        }.distinct()

        val concepts = words
            .filter { it.length >= 3 && it !in stopWords && it !in negationTokens && !it.all(Char::isDigit) }
            .groupingBy { it }
            .eachCount()
            .filter { it.value > 1 }
            .toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
            .take(12)

        return AnalysisReport(
            wordCount = words.size,
            sentenceCount = sentences.size,
            paragraphCount = paragraphCount,
            averageWordsPerSentence = if (sentences.isEmpty()) 0.0 else words.size.toDouble() / sentences.size,
            potentialClaims = claims.take(30),
            uncertaintyMarkers = uncertainty,
            repeatedConcepts = concepts,
            contradictionCandidates = findContradictions(sentences),
            absoluteLanguageSignals = findTextSignals(sentences, absoluteTerms),
            causalSignals = findTextSignals(sentences, causalTerms),
            attributionSignals = findTextSignals(sentences, attributionTerms),
            numericStatements = findNumericStatements(sentences),
            similarSentenceCandidates = findSimilarSentences(sentences)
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
        val normalizedTerm = term.replace('\u200C', ' ')
        val pattern = "(?<![\\p{L}\\p{N}])" + Regex.escape(normalizedTerm) + "(?![\\p{L}\\p{N}])"
        return Regex(pattern, RegexOption.IGNORE_CASE).containsMatchIn(text)
    }

    private fun tokenize(sentence: String): List<String> =
        wordsRegex.findAll(sentence.lowercase(Locale.ROOT))
            .map { it.value }
            .toList()

    private fun findTextSignals(sentences: List<String>, terms: List<String>): List<TextSignal> =
        sentences.mapIndexedNotNull { index, sentence ->
            val searchable = sentence.replace('\u200C', ' ').lowercase(Locale.ROOT)
            val matches = terms.filter { containsTerm(searchable, it) }.distinct()
            if (matches.isEmpty()) null else TextSignal(index + 1, sentence, matches)
        }.take(30)

    private fun findNumericStatements(sentences: List<String>): List<NumericStatement> =
        sentences.mapIndexedNotNull { index, sentence ->
            val values = numberRegex.findAll(sentence).map { it.value.trim() }.distinct().toList()
            if (values.isEmpty()) null else NumericStatement(index + 1, sentence, values)
        }.take(30)

    private data class PreparedSentence(
        val index: Int,
        val text: String,
        val contentTerms: Set<String>,
        val isNegated: Boolean
    )

    /**
     * Tokenization and polarity detection are performed once per sentence.
     * Pair analysis then uses cached sets instead of repeatedly tokenizing
     * the same sentences inside the O(n²) comparison loops.
     */
    private fun prepareSentences(sentences: List<String>): List<PreparedSentence> =
        sentences.mapIndexedNotNull { index, sentence ->
            val terms = tokensForOverlap(sentence)
            if (terms.isEmpty()) {
                null
            } else {
                PreparedSentence(
                    index = index + 1,
                    text = sentence,
                    contentTerms = terms,
                    isNegated = polarity(sentence)
                )
            }
        }

    private fun findContradictions(sentences: List<String>): List<ContradictionCandidate> {
        val prepared = prepareSentences(sentences)
        val results = mutableListOf<ContradictionCandidate>()
        for (i in prepared.indices) {
            val first = prepared[i]
            for (j in i + 1 until prepared.size) {
                val second = prepared[j]
                if (first.isNegated == second.isNegated) continue

                val shared = first.contentTerms.intersect(second.contentTerms).sorted()
                if (shared.size < 2) continue
                val unionSize = first.contentTerms.union(second.contentTerms).size
                val similarity = shared.size.toDouble() / unionSize
                if (similarity >= 0.6) {
                    results += ContradictionCandidate(
                        first.text, second.text, shared.size, shared, similarity
                    )
                    if (results.size >= 10) return results
                }
            }
        }
        return results
    }

    private fun findSimilarSentences(sentences: List<String>): List<SentenceSimilarityCandidate> {
        val prepared = prepareSentences(sentences)
        val results = mutableListOf<SentenceSimilarityCandidate>()
        for (i in prepared.indices) {
            val first = prepared[i]
            for (j in i + 1 until prepared.size) {
                val second = prepared[j]
                if (first.isNegated != second.isNegated) continue

                val shared = first.contentTerms.intersect(second.contentTerms).sorted()
                if (shared.size < 3) continue
                val unionSize = first.contentTerms.union(second.contentTerms).size
                val similarity = shared.size.toDouble() / unionSize
                if (similarity >= 0.8) {
                    results += SentenceSimilarityCandidate(
                        first.index,
                        second.index,
                        first.text,
                        second.text,
                        shared,
                        similarity
                    )
                    if (results.size >= 10) return results
                }
            }
        }
        return results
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
                !it.startsWith("نخواهد") &&
                !it.all(Char::isDigit)
        }.toSet()
}
