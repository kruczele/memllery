package com.gallery.meme.search

import com.gallery.meme.data.Image
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzySearchTest {

    // ── Helpers ──────────────────────────────────────────────────────────────

    private fun img(name: String, tags: String = "") = Image(
        path      = "/fake/$name.jpg",
        fileName  = name,
        extension = "jpg",
        tagsAuto  = tags,
    )

    private val library = listOf(
        img("surprised_pikachu",   "surprised pikachu meme reaction"),
        img("this_is_fine",        "fire dog meme okay chill"),
        img("distracted_boyfriend","distracted looking meme"),
        img("drake_yes_no",        "drake approval meme"),
        img("wojak_crying",        "wojak sad crying meme"),
        img("expanding_brain",     "brain galaxy meme levels"),
        img("cat_table_flip",      "cat angry table flip meme"),
    )

    // Default threshold used across most tests (0.60 normalized)
    private val threshold = 0.60f

    // ── Exact substring ───────────────────────────────────────────────────────

    @Test
    fun `exact substring match in filename returns score 1`() {
        val results = FuzzySearch.search("pikachu", library, fuzzyEnabled = false, threshold = threshold)
        assertEquals(1, results.size)
        assertEquals(1.0f, results[0].score, 0.001f)
        assertEquals("surprised_pikachu", results[0].image.fileName)
    }

    @Test
    fun `exact match is case insensitive`() {
        val results = FuzzySearch.search("PIKACHU", library, fuzzyEnabled = false, threshold = threshold)
        assertEquals(1, results.size)
        assertEquals("surprised_pikachu", results[0].image.fileName)
    }

    @Test
    fun `exact match finds by tag not just filename`() {
        // "fire" is only in the tags of this_is_fine, not in the filename
        val results = FuzzySearch.search("fire", library, fuzzyEnabled = false, threshold = threshold)
        assertEquals(1, results.size)
        assertEquals("this_is_fine", results[0].image.fileName)
    }

    @Test
    fun `no exact match with fuzzy disabled returns empty`() {
        val results = FuzzySearch.search("pikachuu", library, fuzzyEnabled = false, threshold = threshold)
        assertTrue(results.isEmpty())
    }

    // ── Prefix matching ───────────────────────────────────────────────────────

    @Test
    fun `prefix match returns score at least 0_9`() {
        // "pika" is a prefix of "pikachu"; it is also an exact substring of the corpus
        // so score may be 0.9 (prefix path) or 1.0 (exact substring path) — both are fine.
        val results = FuzzySearch.search("pika", library, fuzzyEnabled = true, threshold = threshold)
        assertEquals(1, results.size)
        assertTrue("Expected score >= 0.9", results[0].score >= 0.9f)
    }

    @Test
    fun `multi-word prefix query scores exactly 0_9`() {
        // "dis bra" — "dis" is a prefix of "distracted", "bra" is NOT in that image's corpus.
        // But "sur pika" — "sur" prefix of "surprised", "pika" prefix of "pikachu" — these
        // words together are not a single substring, so the prefix path (0.9) applies.
        val results = FuzzySearch.search("sur pika", library, fuzzyEnabled = true, threshold = threshold)
        assertEquals(1, results.size)
        assertEquals(0.9f, results[0].score, 0.001f)
        assertEquals("surprised_pikachu", results[0].image.fileName)
    }

    @Test
    fun `multi-word query all-prefix match`() {
        // "sur" + "pika" are both prefixes of words in the corpus
        val results = FuzzySearch.search("sur pika", library, fuzzyEnabled = true, threshold = threshold)
        assertEquals(1, results.size)
        assertEquals("surprised_pikachu", results[0].image.fileName)
    }

    // ── Fuzzy (trigram / Levenshtein) ─────────────────────────────────────────

    @Test
    fun `typo one char is recovered by fuzzy`() {
        // "pikchu" is missing an 'a' — should still match surprised_pikachu
        val results = FuzzySearch.search("pikchu", library, fuzzyEnabled = true, threshold = threshold)
        assertEquals(1, results.size)
        assertEquals("surprised_pikachu", results[0].image.fileName)
    }

    @Test
    fun `two char transposition recovered by fuzzy`() {
        // "piakhcu" → pikachu with 2 swaps — may or may not pass strict threshold,
        // but with 0.60 threshold it should pass Levenshtein similarity ~0.64
        val results = FuzzySearch.search("piakhcu", library, fuzzyEnabled = true, threshold = 0.55f)
        assertEquals(1, results.size)
        assertEquals("surprised_pikachu", results[0].image.fileName)
    }

    @Test
    fun `fuzzy disabled with typo returns empty`() {
        val results = FuzzySearch.search("pikchu", library, fuzzyEnabled = false, threshold = threshold)
        assertTrue(results.isEmpty())
    }

    // ── Threshold ─────────────────────────────────────────────────────────────

    @Test
    fun `very high threshold only returns exact matches`() {
        // At threshold 0.99 only exact substring (score=1.0) should pass
        val results = FuzzySearch.search("pikachu", library, fuzzyEnabled = true, threshold = 0.99f)
        assertEquals(1, results.size)
        assertEquals(1.0f, results[0].score, 0.001f)
    }

    @Test
    fun `threshold 0 returns all images for any non-blank query`() {
        val results = FuzzySearch.search("x", library, fuzzyEnabled = true, threshold = 0.0f)
        assertEquals(library.size, results.size)
    }

    // ── Ordering ──────────────────────────────────────────────────────────────

    @Test
    fun `results ordered by score descending`() {
        // "meme" appears in every image's tags — exact hits should come before fuzzy hits
        val results = FuzzySearch.search("meme", library, fuzzyEnabled = true, threshold = threshold)
        assertTrue("Expected at least 2 results", results.size >= 2)
        for (i in 0 until results.size - 1) {
            assertTrue(results[i].score >= results[i + 1].score)
        }
    }

    // ── Edge cases ────────────────────────────────────────────────────────────

    @Test
    fun `blank query returns empty`() {
        val results = FuzzySearch.search("   ", library, fuzzyEnabled = true, threshold = threshold)
        assertTrue(results.isEmpty())
    }

    @Test
    fun `empty library returns empty`() {
        val results = FuzzySearch.search("pikachu", emptyList(), fuzzyEnabled = true, threshold = threshold)
        assertTrue(results.isEmpty())
    }

    @Test
    fun `single character query matches prefix`() {
        val results = FuzzySearch.search("d", library, fuzzyEnabled = true, threshold = 0.5f)
        // "drake_yes_no" and "distracted_boyfriend" both start with 'd'
        val names = results.map { it.image.fileName }
        assertTrue("drake_yes_no" in names || "distracted_boyfriend" in names)
    }

    @Test
    fun `query matching multiple images returns all of them`() {
        // "meme" is in every image's tags
        val results = FuzzySearch.search("meme", library, fuzzyEnabled = false, threshold = threshold)
        assertEquals(library.size, results.size)
    }
}
