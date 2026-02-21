package com.gallery.meme.search

import com.gallery.meme.data.Image
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight fuzzy search engine.
 *
 * Strategy (applied in order, best score wins per image):
 *  1. Exact substring match in any token → score 1.0
 *  2. Every query word is a prefix of some corpus word → score 0.9
 *  3. Trigram similarity (Dice coefficient) between query and corpus → score in [0,1]
 *  4. Levenshtein-based similarity between query and each corpus word → score in [0,1]
 *
 * Results with score < threshold are discarded.
 * When fuzzy is disabled, only exact substring matching is performed.
 */
object FuzzySearch {

    data class Result(val image: Image, val score: Float)

    fun search(
        query: String,
        images: List<Image>,
        fuzzyEnabled: Boolean,
        /** Normalized threshold 0.0–1.0 */
        threshold: Float = 0.65f,
    ): List<Result> {
        if (query.isBlank()) return emptyList()
        val q = query.trim().lowercase()

        return images.mapNotNull { image ->
            val corpus = image.searchCorpus.lowercase()
            val score = score(q, corpus, fuzzyEnabled)
            if (score >= threshold) Result(image, score) else null
        }.sortedByDescending { it.score }
    }

    private fun score(query: String, corpus: String, fuzzyEnabled: Boolean): Float {
        // 1. Exact substring
        if (corpus.contains(query)) return 1.0f

        if (!fuzzyEnabled) return 0f

        val queryWords = query.split(Regex("\\s+")).filter { it.isNotBlank() }
        val corpusWords = corpus.split(Regex("\\s+")).filter { it.isNotBlank() }

        // 2. All query words are prefixes of some corpus word
        val allPrefixes = queryWords.all { qw ->
            corpusWords.any { cw -> cw.startsWith(qw) }
        }
        if (allPrefixes) return 0.9f

        // 3. Trigram similarity (Dice) between full query and corpus
        val trigramScore = diceTrigram(query, corpus)

        // 4. Best Levenshtein similarity between query and any corpus word
        val levScore = if (queryWords.size == 1) {
            corpusWords.maxOfOrNull { levenshteinSimilarity(query, it) } ?: 0f
        } else {
            // For multi-word queries, average the best match per query word
            queryWords.map { qw ->
                corpusWords.maxOfOrNull { cw -> levenshteinSimilarity(qw, cw) } ?: 0f
            }.average().toFloat()
        }

        return max(trigramScore, levScore)
    }

    // ── Trigram (Dice coefficient) ───────────────────────────────────────────

    private fun trigrams(s: String): Set<String> {
        if (s.length < 3) return setOf(s)
        return (0..s.length - 3).map { s.substring(it, it + 3) }.toSet()
    }

    private fun diceTrigram(a: String, b: String): Float {
        val ta = trigrams(a)
        val tb = trigrams(b)
        if (ta.isEmpty() && tb.isEmpty()) return 1f
        val intersection = ta.intersect(tb).size
        return (2.0f * intersection) / (ta.size + tb.size)
    }

    // ── Levenshtein similarity ───────────────────────────────────────────────

    private fun levenshteinDistance(a: String, b: String): Int {
        val m = a.length; val n = b.length
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j
        for (i in 1..m) for (j in 1..n) {
            dp[i][j] = if (a[i - 1] == b[j - 1]) dp[i - 1][j - 1]
            else 1 + min(dp[i - 1][j - 1], min(dp[i - 1][j], dp[i][j - 1]))
        }
        return dp[m][n]
    }

    private fun levenshteinSimilarity(a: String, b: String): Float {
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1f
        return 1f - levenshteinDistance(a, b).toFloat() / maxLen
    }
}
