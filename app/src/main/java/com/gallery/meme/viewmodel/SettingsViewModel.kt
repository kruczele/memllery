package com.gallery.meme.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gallery.meme.data.ImageRepository
import com.gallery.meme.util.AppPreferences
import com.gallery.meme.util.PreferencesManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = PreferencesManager(app)
    private val repo  = ImageRepository(app)

    val preferences: StateFlow<AppPreferences> = prefs.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    fun setMinSearchChars(value: Int) = viewModelScope.launch {
        prefs.setMinSearchChars(value)
    }

    fun setFuzzyEnabled(value: Boolean) = viewModelScope.launch {
        prefs.setFuzzyEnabled(value)
    }

    fun setFuzzyThreshold(value: Int) = viewModelScope.launch {
        prefs.setFuzzyThreshold(value)
    }

    fun setScanFolder(path: String) = viewModelScope.launch {
        prefs.setScanFolder(path)
    }

    fun rescan(folder: String) = viewModelScope.launch {
        repo.rescan(folder)
    }
}
