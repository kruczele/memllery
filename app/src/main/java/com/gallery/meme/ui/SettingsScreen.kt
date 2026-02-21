package com.gallery.meme.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gallery.meme.R
import com.gallery.meme.util.AppPreferences
import com.gallery.meme.viewmodel.SettingsViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader(stringResource(R.string.settings_section_search))
        MinCharsRow(prefs, viewModel)
        FuzzyToggleRow(prefs, viewModel)
        if (prefs.fuzzyEnabled) FuzzyThresholdRow(prefs, viewModel)

        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))

        SectionHeader(stringResource(R.string.settings_section_library))
        ScanFolderRow(prefs, viewModel)
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun MinCharsRow(prefs: AppPreferences, vm: SettingsViewModel) {
    Column {
        LabelWithDesc(
            label = stringResource(R.string.settings_min_chars_label),
            desc  = stringResource(R.string.settings_min_chars_desc),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Slider(
                value = prefs.minSearchChars.toFloat(),
                onValueChange = { vm.setMinSearchChars(it.roundToInt()) },
                valueRange = 1f..10f,
                steps = 8,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = prefs.minSearchChars.toString(),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(end = 4.dp),
            )
        }
    }
}

@Composable
private fun FuzzyToggleRow(prefs: AppPreferences, vm: SettingsViewModel) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.weight(1f)) {
            LabelWithDesc(
                label = stringResource(R.string.settings_fuzzy_label),
                desc  = stringResource(R.string.settings_fuzzy_desc),
            )
        }
        Switch(
            checked = prefs.fuzzyEnabled,
            onCheckedChange = { vm.setFuzzyEnabled(it) },
        )
    }
}

@Composable
private fun FuzzyThresholdRow(prefs: AppPreferences, vm: SettingsViewModel) {
    Column {
        LabelWithDesc(
            label = stringResource(R.string.settings_fuzzy_threshold_label),
            desc  = stringResource(R.string.settings_fuzzy_threshold_desc),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Slider(
                value = prefs.fuzzyThreshold.toFloat(),
                onValueChange = { vm.setFuzzyThreshold(it.roundToInt()) },
                valueRange = 0f..100f,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = prefs.fuzzyThreshold.toString(),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(end = 4.dp),
            )
        }
    }
}

@Composable
private fun ScanFolderRow(prefs: AppPreferences, vm: SettingsViewModel) {
    var folderText by remember(prefs.scanFolder) { mutableStateOf(prefs.scanFolder) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LabelWithDesc(
            label = stringResource(R.string.settings_scan_folder_label),
            desc  = stringResource(R.string.settings_scan_folder_desc),
        )
        OutlinedTextField(
            value = folderText,
            onValueChange = { folderText = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                vm.setScanFolder(folderText)
                vm.rescan(folderText)
            }) {
                Text(stringResource(R.string.settings_rescan_label))
            }
        }
    }
}

@Composable
private fun LabelWithDesc(label: String, desc: String) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium)
    Text(
        text = desc,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
    )
}
