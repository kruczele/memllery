package com.gallery.meme.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a single meme image in the library.
 *
 * Tags come from three sources (merged at scan time):
 *   1. Words split from the filename (e.g. "surprised_cat_funny.jpg" → [surprised, cat, funny])
 *   2. A sidecar file: same name with ".tags" extension, comma-separated words
 *   3. Manual edits saved here in the database
 *
 * [tagsOverride] is null until the user manually edits tags, at which point it replaces
 * the auto-derived tags for search purposes while keeping the originals for display.
 */
@Entity(tableName = "images")
data class Image(
    @PrimaryKey val path: String,          // Absolute file path — unique key
    val fileName: String,                  // Display name (without extension)
    val extension: String,                 // jpg / png / gif / webp
    val tagsAuto: String,                  // Space-separated tags derived from filename + sidecar
    val tagsOverride: String? = null,      // User-edited tags (null = not overridden)
    val dateAdded: Long = System.currentTimeMillis(),
) {
    /** The effective tag set used for search. */
    val effectiveTags: String get() = tagsOverride ?: tagsAuto

    /** All searchable text for this image: filename words + effective tags. */
    val searchCorpus: String get() = "$fileName $effectiveTags"

    val mimeType: String get() = when (extension.lowercase()) {
        "gif"  -> "image/gif"
        "png"  -> "image/png"
        "webp" -> "image/webp"
        else   -> "image/jpeg"
    }
}
