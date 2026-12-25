package com.tripex.pose.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tripex.pose.domain.location.TravelWindow
import com.tripex.pose.domain.settings.AppLanguage
import com.tripex.pose.domain.settings.AppSettingsRepository
import com.tripex.pose.domain.settings.NightMode
import com.tripex.pose.ui.R
import com.tripex.pose.ui.shell.chrome.AppChromeState
import com.tripex.pose.ui.shell.chrome.RegisterChrome
import com.tripex.pose.ui.theme.LocalCartoonStyle
import com.tripex.pose.ui.theme.TripailTheme
import com.tripex.pose.ui.travel.TravelViewModel

/**
 * Settings (E10): five things, and nothing else — language, how the map looks, sound, vibration,
 * how long a trip lasts — and under a line the two ways to bring in past trips.
 *
 * Every change takes effect at once and nothing asks to be saved. There is no "calm mode": calm
 * is how the whole app already behaves.
 */
@Composable
fun SettingsRoute(
    chrome: AppChromeState,
    onBack: () -> Unit,
    onOpenImport: () -> Unit,
    viewModel: LanguageViewModel = hiltViewModel(),
    settingsViewModel: AppSettingsViewModel = hiltViewModel(),
    travel: TravelViewModel = hiltViewModel(),
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val travelState by travel.state.collectAsStateWithLifecycle()

    RegisterChrome(chrome = chrome, title = stringResource(R.string.settings_title), onBack = onBack)

    SettingsScreen(
        language = language,
        onLanguage = viewModel::select,
        settings = settings,
        onNightMode = settingsViewModel::setNightMode,
        onSound = settingsViewModel::setSound,
        onVibration = settingsViewModel::setVibration,
        travelDays = travelState.travelDays,
        onTravelDays = travel::setTravelDays,
        onOpenImport = onOpenImport,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsScreen(
    language: AppLanguage,
    onLanguage: (AppLanguage) -> Unit,
    settings: AppSettingsRepository.Settings,
    onNightMode: (NightMode) -> Unit,
    onSound: (Boolean) -> Unit,
    onVibration: (Boolean) -> Unit,
    travelDays: Int?,
    onTravelDays: (Int?) -> Unit,
    onOpenImport: () -> Unit,
) {
    val cartoon = LocalCartoonStyle.current

    Surface(modifier = Modifier.fillMaxSize(), color = cartoon.paperBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = CHROME_CLEARANCE, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Section(stringResource(R.string.settings_language)) {
                Chips {
                    for (option in AppLanguage.entries) {
                        Choice(
                            // Each language is named in itself: "Polski", not "Polish".
                            label = when (option) {
                                AppLanguage.Polish -> "Polski"
                                AppLanguage.English -> "English"
                            },
                            selected = option == language,
                            onClick = { onLanguage(option) },
                        )
                    }
                }
            }

            Section(stringResource(R.string.settings_map_look)) {
                Chips {
                    Choice(stringResource(R.string.settings_night_auto), settings.nightMode == NightMode.AUTO) {
                        onNightMode(NightMode.AUTO)
                    }
                    Choice(stringResource(R.string.settings_night_off), settings.nightMode == NightMode.OFF) {
                        onNightMode(NightMode.OFF)
                    }
                    Choice(stringResource(R.string.settings_night_on), settings.nightMode == NightMode.ON) {
                        onNightMode(NightMode.ON)
                    }
                }
            }

            SwitchRow(stringResource(R.string.settings_sound), settings.sound, onSound)
            SwitchRow(stringResource(R.string.settings_vibration), settings.vibration, onVibration)

            Section(stringResource(R.string.settings_travel)) {
                Chips {
                    for (days in TravelWindow.DAY_OPTIONS) {
                        Choice(
                            label = if (days == null) {
                                stringResource(R.string.settings_travel_never)
                            } else {
                                pluralStringResource(R.plurals.settings_travel_chip, days, days)
                            },
                            selected = days == travelDays,
                            onClick = { onTravelDays(days) },
                        )
                    }
                }
            }

            HorizontalDivider(color = cartoon.inkPrimary.copy(alpha = 0.15f))

            // Both open the same screen: the safety net for a trip nobody switched on (E9).
            LinkRow(stringResource(R.string.settings_import_photos), onOpenImport)
            LinkRow(stringResource(R.string.settings_import_google), onOpenImport)

            // Information, not a setting: the phone's own backup carries the map (E12).
            Text(
                text = stringResource(R.string.settings_backup),
                style = MaterialTheme.typography.bodyMedium,
                color = cartoon.inkPrimary.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val cartoon = LocalCartoonStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = cartoon.inkPrimary)
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    val cartoon = LocalCartoonStyle.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.bodyLarge) },
        // 48 dp tall: a finger is the pointer, not a cursor.
        modifier = Modifier.heightIn(min = 48.dp),
        colors = FilterChipDefaults.filterChipColors(
            labelColor = cartoon.inkPrimary,
            // The switches' teal, not pink: one accent colour per screen (E12 review).
            selectedContainerColor = cartoon.buttonPrimary.copy(alpha = 0.22f),
            selectedLabelColor = cartoon.inkPrimary,
        ),
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val cartoon = LocalCartoonStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = cartoon.inkPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = cartoon.buttonPrimary),
        )
    }
}

@Composable
private fun LinkRow(label: String, onClick: () -> Unit) {
    val cartoon = LocalCartoonStyle.current
    Text(
        text = label,
        style = MaterialTheme.typography.titleMedium,
        color = cartoon.inkPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    )
}

/** Room for the shared top bar, which the shell draws above this screen. */
private val CHROME_CLEARANCE = 64.dp

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    TripailTheme {
        SettingsScreen(
            language = AppLanguage.Polish,
            onLanguage = {},
            settings = AppSettingsRepository.Settings(),
            onNightMode = {},
            onSound = {},
            onVibration = {},
            travelDays = TravelWindow.DEFAULT_DAYS,
            onTravelDays = {},
            onOpenImport = {},
        )
    }
}
