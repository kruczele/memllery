package com.gallery.meme

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gallery.meme.ui.SearchScreen
import com.gallery.meme.ui.theme.MemeGalleryTheme
import com.gallery.meme.viewmodel.SearchViewModel
import com.gallery.meme.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MemeGalleryTheme {
                val searchVm   = viewModel<SearchViewModel>()
                val settingsVm = viewModel<SettingsViewModel>()

                // Request storage permission and trigger initial scan.
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { results ->
                    if (results.values.all { it }) {
                        val folder = settingsVm.preferences.value.scanFolder
                        settingsVm.rescan(folder)
                    }
                }
                LaunchedEffect(Unit) {
                    val needed = if (Build.VERSION.SDK_INT >= 33)
                        arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
                    else
                        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                    permissionLauncher.launch(needed)
                }

                SearchScreen(
                    searchVm   = searchVm,
                    settingsVm = settingsVm,
                )
            }
        }
    }
}
