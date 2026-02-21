package com.gallery.meme.viewmodel

import com.gallery.meme.data.Image
import com.gallery.meme.search.FuzzySearch
import com.gallery.meme.util.AppPreferences

/**
 * Pure function that maps (query, preferences, image list) → [SearchState].
 * Extracted from [SearchViewModel] so it can be unit-tested without Android deps.
 */
fun computeSearchState(
    query: String,
    prefs: AppPreferences,
    images: List<Image>,
): SearchState {
    val trimmed = query.trim()
    if (trimmed.length < prefs.minSearchChars) return SearchState.Browse(images)

    val hits = FuzzySearch.search(
        query        = trimmed,
        images       = images,
        fuzzyEnabled = prefs.fuzzyEnabled,
        threshold    = prefs.fuzzyThreshold / 100f,
    )
    return if (hits.isEmpty()) SearchState.Empty else SearchState.Results(hits.map { it.image })
}
