package com.gallery.meme.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gallery.meme.data.Image
import com.gallery.meme.data.ImageRepository
import com.gallery.meme.util.AppPreferences
import com.gallery.meme.util.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class SearchViewModel(app: Application) : AndroidViewModel(app) {

    private val repo  = ImageRepository(app)
    private val prefs = PreferencesManager(app)

    val query = MutableStateFlow("")

    val preferences: StateFlow<AppPreferences> = prefs.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    val results: StateFlow<SearchState> = combine(
        query,
        prefs.preferences,
        repo.observeAll(),
    ) { q, appPrefs, allImages ->
        computeSearchState(q, appPrefs, allImages)
    }.stateIn(viewModelScope, SharingStarted.Lazily, SearchState.Browse(emptyList()))
}

sealed interface SearchState {
    /** Query below threshold — show full library as-is. */
    data class Browse(val images: List<Image>) : SearchState
    /** Query met threshold but nothing matched. */
    data object Empty : SearchState
    /** Query met threshold and produced matches. */
    data class Results(val images: List<Image>) : SearchState
}
