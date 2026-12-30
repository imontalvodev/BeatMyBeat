package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.analyze.LyricsBatchState
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsActions
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsUiState
import com.imontalvodev.beatmybeat.ui.feature.update.ReleaseUpdateDialog
import com.imontalvodev.beatmybeat.ui.theme.currentBeatMyBeatThemeProfile
import com.imontalvodev.beatmybeat.ui.theme.rememberReducedMotionSetting

@Composable
internal fun PortadaSettings(state: SettingsUiState, actions: SettingsActions, modifier: Modifier) {
    val palette = currentBeatMyBeatThemeProfile()
    var lyricsOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { actions.loadLyricsStats() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom)))
            .verticalScroll(rememberScrollState())
            .padding(top = 20.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.nav_profile),
            style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = (-0.02).em),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
        )
        PortadaSetHeading(R.string.design_selector_title)
        PortadaSetDesigns(state.design, actions.selectDesign)
        Spacer(Modifier.height(12.dp))

        PortadaSetRow(Icons.Outlined.Folder, R.string.profile_song_location, state.storageLocationLabel) {
            actions.pickStorageLocation()
        }
        PortadaSetRow(
            Icons.Outlined.FolderOpen,
            R.string.profile_open_song_folder,
            stringResource(R.string.profile_open_file_explorer),
            onClick = actions.openStorageFolder,
        )
        PortadaSetRow(
            Icons.AutoMirrored.Outlined.Notes,
            R.string.portada_des_lyrics_row,
            portadaSetLyricsSummary(state.lyricsBatch),
        ) { lyricsOpen = true }
        PortadaSetRow(
            Icons.Outlined.DirectionsCar,
            R.string.profile_android_auto,
            stringResource(R.string.profile_android_auto_hint),
            onClick = actions.openAndroidAuto,
        )
        PortadaSetRow(
            Icons.Outlined.Language,
            R.string.profile_change_language,
            state.currentLanguageName,
            onClick = actions.showLanguageDialog,
        )

        PortadaSetHeading(R.string.portada_des_theme_title)
        PortadaSetTheme(state, actions)

        Spacer(Modifier.height(12.dp))
        PortadaSetRow(
            Icons.Outlined.SystemUpdate,
            R.string.profile_check_updates,
            stringResource(
                if (state.checkingUpdates) {
                    R.string.profile_check_updates_running
                } else {
                    R.string.profile_check_updates_hint
                },
            ),
            busy = state.checkingUpdates,
            onClick = actions.checkForUpdates,
        )
        PortadaSetRow(Icons.Outlined.Code, R.string.profile_source_code, external = true, onClick = actions.openSourceCode)
        PortadaSetRow(
            Icons.Outlined.PrivacyTip,
            R.string.profile_privacy_policy,
            external = true,
            onClick = actions.openPrivacyPolicy,
        )
        PortadaSetRow(Icons.Outlined.Gavel, R.string.profile_license, external = true, onClick = actions.openLicense)

        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                stringResource(R.string.profile_responsible_use),
                stringResource(R.string.profile_about_version, state.versionName),
            ).forEach {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    state.pendingUpdate?.let { ReleaseUpdateDialog(release = it, onDismiss = actions.dismissUpdate) }
    if (state.languageDialogOpen) PortadaSetLanguageDialog(state, actions)
    val batch = state.lyricsBatch
    if (lyricsOpen && batch != null) {
        AlertDialog(
            onDismissRequest = { lyricsOpen = false },
            title = { Text(stringResource(R.string.lyrics_batch_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PortadaDlLyrics(batch, actions.cancelLyricsBatch)
                }
            },
            confirmButton = {
                if (!batch.inProgress) {
                    TextButton(onClick = actions.startLyricsBatch, enabled = batch.canStart) {
                        Text(stringResource(R.string.analyze_lyrics_cta))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { lyricsOpen = false }) { Text(stringResource(R.string.theme_done)) }
            },
        )
    }
}

@Composable
private fun portadaSetLyricsSummary(batch: LyricsBatchState?): String? {
    if (batch == null) return null
    val active = batch.activeBatch
    val stats = batch.stats
    return when {
        active != null -> stringResource(R.string.lyrics_batch_progress_count, active.done, active.total)
        batch.librarySyncing || batch.statsLoading -> stringResource(R.string.analyze_lyrics_scanning)
        !batch.hasTracks -> stringResource(R.string.analyze_lyrics_no_tracks)
        stats == null -> null
        stats.pendingTracks == 0 -> stringResource(R.string.portada_des_lyrics_all_done)
        else -> pluralStringResource(R.plurals.portada_des_lyrics_missing, stats.pendingTracks, stats.pendingTracks)
    }
}

@Composable
private fun PortadaSetHeading(title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.bodyLarge.copy(
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        ),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)
            .semantics { heading() },
    )
}

@Composable
private fun PortadaSetRow(
    icon: ImageVector,
    title: Int,
    subtitle: String? = null,
    external: Boolean = false,
    busy: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 22.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (busy && !rememberReducedMotionSetting()) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Icon(
                if (external) Icons.AutoMirrored.Outlined.OpenInNew else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun PortadaSetLanguageDialog(state: SettingsUiState, actions: SettingsActions) {
    AlertDialog(
        onDismissRequest = actions.dismissLanguageDialog,
        title = { Text(stringResource(R.string.profile_select_language)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                state.languageOptions.forEach { (tag, name) ->
                    val selected = name == state.currentLanguageName
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { actions.chooseLanguage(tag) },
                            )
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = actions.dismissLanguageDialog) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}
