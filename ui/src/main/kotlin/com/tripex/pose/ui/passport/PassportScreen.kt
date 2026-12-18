package com.tripex.pose.ui.passport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tripex.pose.domain.geo.ContinentId
import com.tripex.pose.ui.R
import com.tripex.pose.ui.celebration.stampDate
import com.tripex.pose.ui.celebration.stampInk
import com.tripex.pose.ui.explore.AreaLabels
import com.tripex.pose.ui.explore.CountryFlag
import com.tripex.pose.ui.shell.chrome.AppChromeState
import com.tripex.pose.ui.shell.chrome.RegisterChrome
import com.tripex.pose.ui.theme.TripailTheme

/** The page the stamps are pressed on. */
private val PassportPaper = Color(0xFFE9DDC2)
private val PassportInk = Color(0xFF4E3B26)

/** Room for the shared top bar, which the shell draws above this screen. */
private val CHROME_CLEARANCE = 88.dp

/**
 * The passport (E8): one stamp per country the player has actually been to, two to a row.
 *
 * Opened from the person icon next to the settings cog. Nothing on it can be pressed except back:
 * it is a page to look at, not a list to manage.
 */
@Composable
internal fun PassportRoute(
    chrome: AppChromeState,
    onBack: () -> Unit,
    onPlayHistory: () -> Unit,
    viewModel: PassportViewModel = hiltViewModel(),
) {
    val pages by viewModel.pages.collectAsStateWithLifecycle()

    RegisterChrome(chrome = chrome, title = stringResource(R.string.passport_title), onBack = onBack)

    PassportScreen(pages = pages, onPlayHistory = onPlayHistory)
}

@Composable
private fun PassportScreen(pages: List<StampPage>?, onPlayHistory: () -> Unit = {}) {
    Surface(modifier = Modifier.fillMaxSize(), color = PassportPaper) {
        Box(modifier = Modifier.fillMaxSize()) {
        when {
            // The first answer is on its way: a blank page, not a sad "nothing here".
            pages == null -> Unit
            pages.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.passport_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = PassportInk,
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.Serif,
                )
            }

            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(COLUMNS),
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = CHROME_CLEARANCE, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(pages, key = { it.iso2 }) { page ->
                    StampCanvas(
                        iso2 = page.iso2,
                        name = AreaLabels.country(page.iso2),
                        flag = CountryFlag.of(page.iso2),
                        date = stampDate(page.firstAt),
                        ink = stampInk(page.continent),
                    )
                }
            }
        }
            // "My story": the map told again from the first place to today. Only with something
            // to tell.
            if (!pages.isNullOrEmpty()) {
                TextButton(
                    onClick = onPlayHistory,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .safeDrawingPadding()
                        .padding(bottom = 12.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = PassportInk)
                    Text(
                        text = stringResource(R.string.history_play),
                        color = PassportInk,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

private const val COLUMNS = 2

@Preview(showBackground = true, name = "Passport with stamps")
@Composable
private fun PassportPreview() {
    TripailTheme {
        PassportScreen(
            pages = listOf(
                StampPage("CZ", 1_740_000_000_000L, ContinentId.Europe),
                StampPage("PL", 1_700_000_000_000L, ContinentId.Europe),
                StampPage("JP", 1_650_000_000_000L, ContinentId.Asia),
            ),
        )
    }
}

@Preview(showBackground = true, name = "Empty passport")
@Composable
private fun PassportEmptyPreview() {
    TripailTheme { PassportScreen(pages = emptyList()) }
}
