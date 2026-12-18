package com.tripex.pose.ui.importer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tripex.pose.domain.usecase.ImportHistoryUseCase.Progress
import com.tripex.pose.domain.usecase.ImportHistoryUseCase.Summary
import com.tripex.pose.ui.R
import com.tripex.pose.ui.components.ChunkyButton
import com.tripex.pose.ui.shell.chrome.AppChromeState
import com.tripex.pose.ui.shell.chrome.RegisterChrome
import com.tripex.pose.ui.theme.LocalCartoonStyle
import com.tripex.pose.ui.theme.TripailTheme
import java.text.NumberFormat

/** Room for the shared top bar, which the shell draws above this screen. */
private val CHROME_CLEARANCE = 88.dp

/**
 * Bringing in past trips (E9): two big buttons, one sentence about privacy, and — only after the
 * player chose — the permission or the file picker. Nothing is asked when this screen opens.
 */
@Composable
internal fun ImportRoute(
    chrome: AppChromeState,
    onBack: () -> Unit,
    onShowMap: () -> Unit,
    viewModel: ImportViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current

    RegisterChrome(chrome = chrome, title = stringResource(R.string.import_title), onBack = onBack)

    val photoPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (context.canReadPhotos()) viewModel.importPhotos() else viewModel.photoAccessRefused()
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importFile(uri)
    }

    ImportScreen(
        ui = ui,
        onFromPhotos = {
            if (context.canReadPhotos()) viewModel.importPhotos() else photoPermissions.launch(photoPermissionList())
        },
        onPickFile = { filePicker.launch(arrayOf("*/*")) },
        onStop = viewModel::stop,
        onAgain = viewModel::reset,
        onShowMap = onShowMap,
    )
}

@Composable
private fun ImportScreen(
    ui: ImportViewModel.UiState,
    onFromPhotos: () -> Unit,
    onPickFile: () -> Unit,
    onStop: () -> Unit,
    onAgain: () -> Unit,
    onShowMap: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (ui) {
                is ImportViewModel.UiState.Idle -> Choice(ui.problem, onFromPhotos, onPickFile)
                is ImportViewModel.UiState.Running -> Running(ui.progress, onStop)
                is ImportViewModel.UiState.Done -> Done(ui.summary, onShowMap)
                ImportViewModel.UiState.Stopped -> Stopped(onAgain, onShowMap)
            }
        }
    }
}

@Composable
private fun Choice(problem: ImportViewModel.Problem?, onFromPhotos: () -> Unit, onPickFile: () -> Unit) {
    val cartoon = LocalCartoonStyle.current
    var googleOpen by remember { mutableStateOf(false) }

    Text(
        text = stringResource(R.string.import_privacy),
        style = MaterialTheme.typography.bodyLarge,
        color = cartoon.inkPrimary,
    )
    ChunkyButton(
        text = stringResource(R.string.import_from_photos),
        onClick = onFromPhotos,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedButton(onClick = { googleOpen = !googleOpen }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.import_from_google), color = cartoon.inkPrimary)
    }
    if (googleOpen) {
        Text(
            text = stringResource(R.string.import_google_steps),
            style = MaterialTheme.typography.bodyMedium,
            color = cartoon.inkPrimary,
        )
        ChunkyButton(
            text = stringResource(R.string.import_pick_file),
            onClick = onPickFile,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (problem != null) {
        Text(
            text = stringResource(
                when (problem) {
                    ImportViewModel.Problem.NotATimeline -> R.string.import_error_file
                    ImportViewModel.Problem.NoPhotoAccess -> R.string.import_error_photos
                    ImportViewModel.Problem.Failed -> R.string.import_error_failed
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = cartoon.accentPinkShadow,
        )
    }
}

@Composable
private fun Running(progress: Progress?, onStop: () -> Unit) {
    val cartoon = LocalCartoonStyle.current
    val number = NumberFormat.getIntegerInstance()
    val text = when (progress) {
        is Progress.ReadingPhotos -> stringResource(
            R.string.import_reading_photos,
            number.format(progress.done),
            number.format(progress.total),
        )
        Progress.ReadingFile, null -> stringResource(R.string.import_reading_file)
        Progress.Drawing -> stringResource(R.string.import_drawing)
        is Progress.FindingCities -> stringResource(R.string.import_cities, progress.done, progress.total)
        is Progress.Finished -> ""
    }
    Text(text = text, style = MaterialTheme.typography.titleMedium, color = cartoon.inkPrimary)
    val fraction = when (progress) {
        is Progress.ReadingPhotos -> if (progress.total > 0) progress.done.toFloat() / progress.total else null
        is Progress.FindingCities -> if (progress.total > 0) progress.done.toFloat() / progress.total else null
        else -> null
    }
    if (fraction != null) {
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth(), color = cartoon.accentPink)
    } else {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = cartoon.accentPink)
    }
    OutlinedButton(onClick = onStop) { Text(stringResource(R.string.import_stop), color = cartoon.inkPrimary) }
}

@Composable
private fun Done(summary: Summary, onShowMap: () -> Unit) {
    val cartoon = LocalCartoonStyle.current
    val number = NumberFormat.getIntegerInstance()
    val places = pluralStringResource(R.plurals.import_places, summary.newPlaces, number.format(summary.newPlaces))
    val cities = pluralStringResource(R.plurals.stats_cities, summary.cities, summary.cities)
    Text(
        text = stringResource(R.string.import_result, places, cities),
        style = MaterialTheme.typography.titleLarge,
        color = cartoon.inkPrimary,
    )
    if (summary.countries > 0) {
        Text(
            text = pluralStringResource(R.plurals.import_stamps, summary.countries, summary.countries),
            style = MaterialTheme.typography.bodyLarge,
            color = cartoon.inkPrimary,
        )
    }
    if (summary.offline) {
        Text(
            text = stringResource(R.string.import_offline_note),
            style = MaterialTheme.typography.bodyMedium,
            color = cartoon.inkPrimary,
            textAlign = TextAlign.Start,
        )
    }
    ChunkyButton(text = stringResource(R.string.import_show_map), onClick = onShowMap)
}

@Composable
private fun Stopped(onAgain: () -> Unit, onShowMap: () -> Unit) {
    val cartoon = LocalCartoonStyle.current
    Text(
        text = stringResource(R.string.import_stopped),
        style = MaterialTheme.typography.titleMedium,
        color = cartoon.inkPrimary,
    )
    ChunkyButton(text = stringResource(R.string.import_show_map), onClick = onShowMap)
    OutlinedButton(onClick = onAgain) { Text(stringResource(R.string.import_again), color = cartoon.inkPrimary) }
}

/** What to ask for, by Android version; the location tags of photos need their own permission. */
private fun photoPermissionList(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        Manifest.permission.ACCESS_MEDIA_LOCATION,
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.ACCESS_MEDIA_LOCATION,
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE,
        Manifest.permission.ACCESS_MEDIA_LOCATION,
    )
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

/** Any one of the ways to see photos is enough; "selected photos only" on Android 14 counts. */
private fun Context.canReadPhotos(): Boolean {
    fun has(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
            has(Manifest.permission.READ_MEDIA_IMAGES) || has(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> has(Manifest.permission.READ_MEDIA_IMAGES)
        else -> has(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

@Preview(showBackground = true)
@Composable
private fun ImportChoicePreview() {
    TripailTheme {
        ImportScreen(ImportViewModel.UiState.Idle(), {}, {}, {}, {}, {})
    }
}

@Preview(showBackground = true)
@Composable
private fun ImportDonePreview() {
    TripailTheme {
        ImportScreen(
            ImportViewModel.UiState.Done(Summary(newPlaces = 1240, cities = 18, countries = 2, offline = false)),
            {}, {}, {}, {}, {},
        )
    }
}
