package com.gallery.meme.viewmodel

import com.gallery.meme.data.Image
import com.gallery.meme.util.AppPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for [computeSearchState] — the pure function extracted from SearchViewModel.
 * Covers Browse / Results / Empty state transitions and threshold boundary behaviour.
 */
class SearchStateTest {

    private val prefs = AppPreferences(
        minSearchChars = 2,
        fuzzyEnabled   = true,
        fuzzyThreshold = 65,
        scanFolder     = "/fake",
    )

    private fun img(name: String, tags: String = "") = Image(
        path      = "/fake/$name.jpg",
        fileName  = name,
        extension = "jpg",
        tagsAuto  = tags,
    )

    private val library = listOf(
        img("surprised_pikachu", "surprised pikachu meme"),
        img("this_is_fine",      "fire dog okay meme"),
        img("wojak_crying",      "wojak sad crying meme"),
    )

    // ── Browse state (below threshold) ────────────────────────────────────────

    @Test
    fun `empty query produces Browse with all images`() {
        val state = computeSearchState("", prefs, library)
        assertTrue(state is SearchState.Browse)
        assertEquals(library, (state as SearchState.Browse).images)
    }

    @Test
    fun `single char query below threshold produces Browse`() {
        val state = computeSearchState("p", prefs, library)
        assertTrue(state is SearchState.Browse)
    }

    @Test
    fun `query exactly at threshold triggers search`() {
        // minSearchChars = 2, so "pi" (length 2) should trigger search
        val state = computeSearchState("pi", prefs, library)
        assertTrue(state is SearchState.Results)
        val results = (state as SearchState.Results).images
        assertEquals(1, results.size)
        assertEquals("surprised_pikachu", results[0].fileName)
    }

    @Test
    fun `Browse state shows all images regardless of content`() {
        val state = computeSearchState("x", prefs, library)
        // "x" is length 1 < minSearchChars(2) → Browse
        assertTrue(state is SearchState.Browse)
        assertEquals(3, (state as SearchState.Browse).images.size)
    }

    // ── Results state ─────────────────────────────────────────────────────────

    @Test
    fun `matching query produces Results with correct images`() {
        val state = computeSearchState("pikachu", prefs, library)
        assertTrue(state is SearchState.Results)
        val results = (state as SearchState.Results).images
        assertEquals(1, results.size)
        assertEquals("surprised_pikachu", results[0].fileName)
    }

    @Test
    fun `query matching multiple images returns all of them in Results`() {
        val state = computeSearchState("meme", prefs, library)
        assertTrue(state is SearchState.Results)
        assertEquals(3, (state as SearchState.Results).images.size)
    }

    @Test
    fun `fuzzy match on typo returns Results`() {
        val state = computeSearchState("pikchu", prefs, library)
        assertTrue(state is SearchState.Results)
        val results = (state as SearchState.Results).images
        assertEquals("surprised_pikachu", results[0].fileName)
    }

    // ── Empty state ────────────────────────────────────────────────────────────

    @Test
    fun `query meeting threshold with no matches produces Empty`() {
        val state = computeSearchState("zzzzz", prefs, library)
        assertTrue(state is SearchState.Empty)
    }

    @Test
    fun `fuzzy disabled and no exact match produces Empty`() {
        val noFuzzyPrefs = prefs.copy(fuzzyEnabled = false)
        val state = computeSearchState("pikchu", noFuzzyPrefs, library)
        assertTrue(state is SearchState.Empty)
    }

    // ── MinSearchChars boundary ───────────────────────────────────────────────

    @Test
    fun `minSearchChars=1 makes single char trigger search`() {
        val singleCharPrefs = prefs.copy(minSearchChars = 1)
        val state = computeSearchState("p", singleCharPrefs, library)
        // "p" is a prefix/substring of "pikachu" — should find surprised_pikachu
        assertTrue(state is SearchState.Results)
    }

    @Test
    fun `minSearchChars=5 keeps 4-char query in Browse`() {
        val highThreshPrefs = prefs.copy(minSearchChars = 5)
        val state = computeSearchState("pika", highThreshPrefs, library)
        assertTrue(state is SearchState.Browse)
    }
}
