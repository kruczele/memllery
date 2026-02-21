package com.gallery.meme.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Tests for [TagParser] — pure utility that derives tags from filenames and sidecar files.
 * Written first; TagParser is extracted from ImageRepository to make these testable.
 */
class TagParserTest {

    @get:Rule
    val tmp = TemporaryFolder()

    // ── Filename splitting ────────────────────────────────────────────────────

    @Test
    fun `underscore-separated filename splits into words`() {
        val tags = TagParser.fromFilename("surprised_pikachu_meme")
        assertEquals(listOf("surprised", "pikachu", "meme"), tags)
    }

    @Test
    fun `hyphen-separated filename splits into words`() {
        val tags = TagParser.fromFilename("this-is-fine")
        assertEquals(listOf("this", "is", "fine"), tags)
    }

    @Test
    fun `camelCase filename splits into words`() {
        val tags = TagParser.fromFilename("drakeYesNo")
        assertEquals(listOf("drake", "yes", "no"), tags)
    }

    @Test
    fun `mixed delimiters produce clean lowercase words`() {
        val tags = TagParser.fromFilename("Cat_Table-Flip")
        assertEquals(listOf("cat", "table", "flip"), tags)
    }

    @Test
    fun `single word filename produces one tag`() {
        val tags = TagParser.fromFilename("wojak")
        assertEquals(listOf("wojak"), tags)
    }

    @Test
    fun `blank filename produces empty list`() {
        val tags = TagParser.fromFilename("  ")
        assertTrue(tags.isEmpty())
    }

    @Test
    fun `duplicate words from filename are deduplicated`() {
        val tags = TagParser.fromFilename("cat_cat_meme")
        assertEquals(listOf("cat", "meme"), tags)
    }

    // ── Sidecar file ──────────────────────────────────────────────────────────

    @Test
    fun `sidecar file comma-separated tags are read`() {
        val img = tmp.newFile("surprised_pikachu.jpg")
        val sidecar = File(tmp.root, "surprised_pikachu.tags")
        sidecar.writeText("electric, yellow, anime")

        val tags = TagParser.fromSidecar(img)
        assertEquals(listOf("electric", "yellow", "anime"), tags)
    }

    @Test
    fun `sidecar file newline-separated tags are read`() {
        val img = tmp.newFile("drake.jpg")
        val sidecar = File(tmp.root, "drake.tags")
        sidecar.writeText("approval\nchoice\nhip-hop")

        val tags = TagParser.fromSidecar(img)
        assertEquals(listOf("approval", "choice", "hip-hop"), tags)
    }

    @Test
    fun `missing sidecar returns empty list`() {
        val img = tmp.newFile("no_sidecar.jpg")
        val tags = TagParser.fromSidecar(img)
        assertTrue(tags.isEmpty())
    }

    @Test
    fun `sidecar tags are lowercased`() {
        val img = tmp.newFile("wojak.jpg")
        val sidecar = File(tmp.root, "wojak.tags")
        sidecar.writeText("Sad, CRYING, Wojak")

        val tags = TagParser.fromSidecar(img)
        assertEquals(listOf("sad", "crying", "wojak"), tags)
    }

    // ── Combined ─────────────────────────────────────────────────────────────

    @Test
    fun `merged tags deduplicate across filename and sidecar`() {
        val img = tmp.newFile("surprised_pikachu.jpg")
        val sidecar = File(tmp.root, "surprised_pikachu.tags")
        sidecar.writeText("surprised, electric")

        val tags = TagParser.merge(img)
        // "surprised" from both sources → deduplicated
        assertFalse(tags.count { it == "surprised" } > 1)
        assertTrue("pikachu" in tags)
        assertTrue("electric" in tags)
    }

    @Test
    fun `merge returns space-separated string`() {
        val img = tmp.newFile("this_is_fine.jpg")
        val result = TagParser.mergeAsString(img)
        // Should be "this is fine" (space-separated)
        assertTrue(result.contains("this"))
        assertTrue(result.contains("is"))
        assertTrue(result.contains("fine"))
        assertFalse(result.contains(",")) // no commas — space-separated
    }
}
