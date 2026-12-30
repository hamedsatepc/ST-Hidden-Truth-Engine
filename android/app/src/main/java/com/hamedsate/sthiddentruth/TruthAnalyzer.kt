package com.hamedsate.sthiddentruth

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

object TruthAnalyzer {
    private val sentenceSplit = Regex("(?<=[.!?؟])\\s+|\\n+")
    private val wordsRegex = Regex("[\\p{L}\\p{N}]+")
    private val uncertaintyTerms = listOf(
        "maybe", "perhaps", "possibly", "probably", "might", "could", "allegedly",
        "apparently", "seems", "suggests", "unclear", "unknown", "احتمالا", "احتمالاً",
        "شاید", "ممکن", "احتمالی", "ظاهرا", "ظاهراً", "گفته می‌شود", "نامشخص", "شواهد"
    )
    private val claimMarkers = listOf(
        " is ", " are ", " was ", " were ", " will ", " can ", " must ", " has ",
        " have ", " not ", " never ", " always ", "این", "است", "هست", "نیست",
        "بود", "شد", "می‌شود", "خواهد", "باید", "هرگز", "همیشه"
    )
    private val stopWords = setOf(
        "the", "a", "an", "and", "or", "but", "is", "are", "was", "were", "be",
        "been", "being", "to", "of", "in", "on", "at", "for", "from", "with",
        "by", "as", "it", "this", "that", "these", "those", "he", "she", "they",
        "we", "you", "i", "his", "her", "their", "our", "not", "no", "یک", "و",
        "یا", "اما", "از", "به", "در", "با", "برای", "که", "این", "آن", "را",
        "است", "هست", "بود", "شد", "می", "شود", "خواهد", "باید", "اگر", "تا"
    )

    fun analyze(input: String): AnalysisReport {
        val normalized = input.trim()
        val sentences = sentenceSplit.split(normalized)
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val words = wordsRegex.findAll(normalized).map { it.value.lowercase() }.toList()

        val claims = sentences.filter { sentence ->
            val lower = " ${sentence.lowercase()} "
            wordsRegex.findAll(sentence).count() >= 4 &&
                claimMarkers.any { lower.contains(it) }
        }.distinct()

        val uncertainty = uncertaintyTerms.filter { term ->
            normalized.contains(term, ignoreCase = true)
        }.distinct()

        val concepts = words
            .filter { it.length >= 3 && it !in stopWords }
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
        val lower = sentence.lowercase()
        val negatives = listOf(" not ", " never ", "n't", " no ", "نیست", "نیستند", "نمی", "هرگز")
        return negatives.any { lower.contains(it) }
    }

    private fun tokensForOverlap(sentence: String): Set<String> =
        wordsRegex.findAll(sentence.lowercase())
            .map { it.value }
            .filter { it.length >= 3 && it !in stopWords && it !in setOf("not", "never", "نیست", "هرگز") }
            .toSet()
}
