package com.gallery.meme.util

import java.io.File

/**
 * Pure utility for deriving image tags from filenames and sidecar files.
 * Extracted from ImageRepository so it can be unit-tested without Android deps.
 */
object TagParser {

    /**
     * Splits a filename (without extension) into lowercase words.
     * Handles: underscores, hyphens, spaces, and camelCase.
     */
    fun fromFilename(nameNoExt: String): List<String> =
        nameNoExt
            .replace(Regex("[_\\-]+"), " ")
            .replace(Regex("([a-z])([A-Z])"), "$1 $2") // camelCase → camel Case
            .split(Regex("\\s+"))
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()

    /**
     * Reads a sidecar `<name>.tags` file next to [imageFile] (comma or newline separated).
     * Returns empty list if no sidecar file exists.
     */
    fun fromSidecar(imageFile: File): List<String> {
        val sidecar = File(imageFile.parent, "${imageFile.nameWithoutExtension}.tags")
        if (!sidecar.exists()) return emptyList()
        return sidecar.readText()
            .split(Regex("[,\\n]+"))
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
    }

    /**
     * Merges filename-derived tags and sidecar tags into a deduplicated list.
     */
    fun merge(imageFile: File): List<String> =
        (fromFilename(imageFile.nameWithoutExtension) + fromSidecar(imageFile)).distinct()

    /**
     * Like [merge] but returns a space-separated string suitable for [Image.tagsAuto].
     */
    fun mergeAsString(imageFile: File): String = merge(imageFile).joinToString(" ")
}
