package com.tripex.pose.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.tripex.pose.domain.location.TravelWindow
import com.tripex.pose.ui.travel.TravelViewModel
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tripex.pose.domain.settings.AppLanguage
import com.tripex.pose.ui.R
import com.tripex.pose.ui.shell.chrome.AppChromeState
import com.tripex.pose.ui.shell.chrome.RegisterChrome
import com.tripex.pose.ui.theme.LocalCartoonStyle
import com.tripex.pose.ui.theme.TripailTheme

/**
 * Settings, with one real entry (V3.5.3).
 *
 * The cog used to raise a "coming soon" snackbar. It now opens this, because there is finally
 * something to configure — and changing it takes effect immediately, without a restart and
 * without losing your place in the map.
 */
@Composable
fun SettingsRoute(
    chrome: AppChromeState,
    onBack: () -> Unit,
    onOpenImport: () -> Unit,
    viewModel: LanguageViewModel = hiltViewModel(),
    travel: TravelViewModel = hiltViewModel(),
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val travelState by travel.state.collectAsStateWithLifecycle()

    RegisterChrome(chrome = chrome, title = stringResource(R.string.settings_title), onBack = onBack)

    SettingsScreen(
        selected = language,
        onSelect = viewModel::select,
        travelDays = travelState.travelDays,
        onTravelDays = travel::setTravelDays,
        onOpenImport = onOpenImport,
    )
}

@Composable
private fun SettingsScreen(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    travelDays: Int? = TravelWindow.DEFAULT_DAYS,
    onTravelDays: (Int?) -> Unit = {},
    onOpenImport: () -> Unit = {},
) {
    val cartoon = LocalCartoonStyle.current

    Surface(modifier = Modifier.fillMaxSize(), color = cartoon.paperBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp)
                .padding(top = CHROME_CLEARANCE),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_language),
                style = MaterialTheme.typography.titleMedium,
                color = cartoon.inkPrimary,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            for (language in AppLanguage.entries) {
                LanguageRow(
                    label = when (language) {
                        AppLanguage.Polish -> "Polski"
                        AppLanguage.English -> "English"
                    },
                    isSelected = language == selected,
                    onSelect = { onSelect(language) },
                )
            }

            // How long a trip runs before it switches itself off (E6).
            Text(
                text = stringResource(R.string.settings_travel),
                style = MaterialTheme.typography.titleMedium,
                color = cartoon.inkPrimary,
                modifier = Modifier.padding(top = 20.dp, bottom = 12.dp),
            )
            for (days in TravelWindow.DAY_OPTIONS) {
                LanguageRow(
                    label = if (days == null) {
                        stringResource(R.string.settings_travel_never)
                    } else {
                        pluralStringResource(R.plurals.settings_travel_days, days, days)
                    },
                    isSelected = days == travelDays,
                    onSelect = { onTravelDays(days) },
                )
            }

            // Both rows open the same screen: the safety net for a trip nobody switched on (E9).
            Text(
                text = stringResource(R.string.settings_import_photos),
                style = MaterialTheme.typography.titleMedium,
                color = cartoon.inkPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenImport)
                    .padding(top = 20.dp, bottom = 12.dp),
            )
            Text(
                text = stringResource(R.string.settings_import_google),
                style = MaterialTheme.typography.titleMedium,
                color = cartoon.inkPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenImport)
                    .padding(vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun LanguageRow(
    label: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    val cartoon = LocalCartoonStyle.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cartoon.paperBg,
        shadowElevation = if (isSelected) 4.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = isSelected, onClick = onSelect),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected = isSelected, onClick = onSelect)
                // Each language is named in itself: "Polski", not "Polish".
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = cartoon.inkPrimary,
                )
            }
        }
    }
}

/** Room for the shared top bar, which the shell draws above this screen. */
private val CHROME_CLEARANCE = 64.dp

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    TripailTheme { SettingsScreen(selected = AppLanguage.Polish, onSelect = {}) }
}
