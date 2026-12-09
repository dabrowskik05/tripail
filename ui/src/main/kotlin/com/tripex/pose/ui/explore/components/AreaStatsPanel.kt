package com.tripex.pose.ui.explore.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tripex.pose.domain.geo.AreaCoverage
import com.tripex.pose.domain.usecase.CollectionStats
import com.tripex.pose.ui.R
import com.tripex.pose.ui.components.ChunkyButton
import com.tripex.pose.ui.theme.LocalCartoonStyle
import com.tripex.pose.ui.theme.TripailTheme

private val PanelShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
private val ProgressHeight = 6.dp
private const val PERCENT = 100f
private const val DETAIL_ALPHA = 0.75f

/**
 * Bottom card describing the selected area (E8): one big number, a thin bar, one small line.
 *
 * ```
 * 🇵🇱 Polska
 * 12 miast
 * ━━━━━━━━━━━━
 * 34% okolic · regiony 5/16
 * ```
 *
 * The number is a count you can be proud of and never a fraction of anything, so it cannot be
 * "behind". The fraction lives in the bar and the small line, as a share of *neighbourhoods*.
 * [CollectionStats.regionsTotal] of `0` leaves the regions out; no data is shown as zeros and an
 * empty bar, never as an apology.
 *
 * ### Two things it no longer does
 *
 * It used to carry an "Explore map" button and a "Regions" toggle. Both are gone: the map level
 * is reached by navigating down, and regions are tappable directly (V3.2.4, V3.3.1). The panel
 * is now purely a description of where you are.
 *
 * It also used to replace the progress bar with "no data about this area" when coverage could
 * not be measured — which reached real countries whose polygon was simply smaller than one cell
 * at the measuring resolution. The bar is now always drawn, and unknown reads as `0%`
 * (V3.3.8).
 */
@Composable
internal fun AreaStatsPanel(
    flag: String,
    title: String,
    coverage: AreaCoverage,
    stats: CollectionStats,
    modifier: Modifier = Modifier,
    /**
     * Optional reveal / cover action.
     *
     * The country level passes none — a country is not something to claim in one press
     * (§8.1 pt 5). The region level does, because a region is the largest thing the player may
     * deliberately take, and taking it has to be undoable from the same spot.
     */
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val cartoon = LocalCartoonStyle.current

    PanelCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = flag, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = cartoon.inkPrimary,
                )
            }

            CollectionBlock(
                headline = pluralStringResource(R.plurals.stats_cities, stats.cities, stats.cities),
                fraction = coverage.fractionOrZero,
                stats = stats,
            )

            if (actionLabel != null) {
                ChunkyButton(
                    text = actionLabel,
                    onClick = { onAction?.invoke() },
                    enabled = onAction != null,
                )
            }
        }
    }
}

/**
 * The paper card every bottom panel of the map levels stands on.
 *
 * The Surface itself runs to the bottom edge so the strip under the system bar keeps the
 * panel's colour; only the content is lifted above the bar.
 */
@Composable
internal fun PanelCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val cartoon = LocalCartoonStyle.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PanelShape,
        color = cartoon.paperBg,
        shadowElevation = 12.dp,
    ) {
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) { content() }
    }
}

/**
 * The headline, the bar under it and the small line below that. Shared by the country, region
 * and continent cards so they cannot drift apart.
 */
@Composable
internal fun CollectionBlock(
    headline: String,
    fraction: Float?,
    stats: CollectionStats,
    modifier: Modifier = Modifier,
) {
    val cartoon = LocalCartoonStyle.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = headline,
            style = MaterialTheme.typography.headlineMedium,
            color = cartoon.inkPrimary,
        )
        if (fraction != null) {
            ProgressBar(fraction)
            // Anything discovered shows as at least 1%: "0%" next to a city would read as a bug.
            val percent = (fraction * PERCENT).toInt().coerceAtLeast(if (fraction > 0f) 1 else 0)
            Text(
                text = if (stats.regionsTotal > 0) {
                    stringResource(R.string.stats_areas_regions, percent, stats.regionsVisited, stats.regionsTotal)
                } else {
                    stringResource(R.string.stats_areas, percent)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = cartoon.inkPrimary.copy(alpha = DETAIL_ALPHA),
            )
        }
    }
}

@Composable
private fun ProgressBar(fraction: Float) {
    val cartoon = LocalCartoonStyle.current
    LinearProgressIndicator(
        progress = { fraction },
        modifier = Modifier
            .fillMaxWidth()
            .height(ProgressHeight)
            .clip(RoundedCornerShape(ProgressHeight / 2))
            .background(cartoon.inkPrimary.copy(alpha = 0.12f)),
        color = cartoon.accentPink,
        trackColor = androidx.compose.ui.graphics.Color.Transparent,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

@Preview(showBackground = true)
@Composable
private fun AreaStatsPanelPreview() {
    TripailTheme {
        AreaStatsPanel(
            flag = "🇵🇱",
            title = "Polska",
            coverage = AreaCoverage.Known(
                fraction = 0.34f,
                resolution = 5,
                areaCells = 1_240,
                discoveredCells = 420,
            ),
            stats = CollectionStats(cities = 12, regionsVisited = 5, regionsTotal = 16),
        )
    }
}

@Preview(showBackground = true, name = "Nothing discovered yet")
@Composable
private fun AreaStatsPanelEmptyPreview() {
    TripailTheme {
        AreaStatsPanel(
            flag = "🇱🇺",
            title = "Luksemburg",
            coverage = AreaCoverage.Unavailable,
            stats = CollectionStats(),
        )
    }
}

/** Centers a short note inside the panel width — used for the region hint. */
@Composable
internal fun PanelHint(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
) {
    val cartoon = LocalCartoonStyle.current
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = cartoon.inkPrimary,
        textAlign = textAlign,
        modifier = modifier.fillMaxWidth(),
    )
}
