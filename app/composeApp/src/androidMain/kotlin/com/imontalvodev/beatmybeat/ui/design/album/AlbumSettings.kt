package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.design.AppDesign
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsActions
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsUiState
import com.imontalvodev.beatmybeat.ui.feature.update.ReleaseUpdateDialog

@Composable
internal fun AlbumSettings(state: SettingsUiState, actions: SettingsActions, modifier: Modifier) {
    Column(modifier.fillMaxSize().background(AlbumColors.White).verticalScroll(rememberScrollState())) {
        AlbumScreenTitle(stringResource(R.string.nav_profile), Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp))
        Text(
            stringResource(R.string.profile_about_version, state.versionName),
            style = MaterialTheme.typography.bodyMedium,
            color = AlbumColors.Muted,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )

        SettingsHeading(R.string.settings_section_appearance)
        AlbumDesignSelector(state.design, actions.selectDesign)
        Text(
            stringResource(R.string.album_themes_note),
            style = MaterialTheme.typography.bodyMedium,
            color = AlbumColors.Muted,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )

        SettingsHeading(R.string.settings_section_library)
        AlbumOptionRow(
            stringResource(R.string.profile_song_location),
            subtitle = state.storageLocationLabel,
            icon = Icons.Rounded.Folder,
            trailing = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            onClick = actions.pickStorageLocation,
        )
        AlbumOptionRow(
            stringResource(R.string.profile_open_song_folder),
            subtitle = stringResource(R.string.profile_open_file_explorer),
            icon = Icons.Rounded.FolderOpen,
            trailing = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            onClick = actions.openStorageFolder,
        )

        SettingsHeading(R.string.settings_section_general)
        AlbumOptionRow(
            stringResource(R.string.profile_change_language),
            subtitle = state.currentLanguageName,
            icon = Icons.Rounded.Language,
            trailing = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            onClick = actions.showLanguageDialog,
        )
        AlbumOptionRow(
            stringResource(R.string.profile_android_auto),
            subtitle = stringResource(R.string.profile_android_auto_hint),
            icon = Icons.Rounded.DirectionsCar,
            trailing = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            onClick = actions.openAndroidAuto,
        )
        AlbumOptionRow(
            stringResource(R.string.profile_check_updates),
            subtitle = stringResource(
                if (state.checkingUpdates) R.string.profile_check_updates_running
                else R.string.profile_check_updates_hint,
            ),
            icon = Icons.Rounded.SystemUpdate,
            enabled = !state.checkingUpdates,
            onClick = actions.checkForUpdates,
        )

        SettingsHeading(R.string.settings_section_about)
        AlbumOptionRow(
            stringResource(R.string.profile_source_code),
            icon = Icons.Rounded.Code,
            trailing = Icons.AutoMirrored.Rounded.OpenInNew,
            onClick = actions.openSourceCode,
        )
        AlbumOptionRow(
            stringResource(R.string.profile_privacy_policy),
            icon = Icons.Rounded.PrivacyTip,
            trailing = Icons.AutoMirrored.Rounded.OpenInNew,
            onClick = actions.openPrivacyPolicy,
        )
        AlbumOptionRow(
            stringResource(R.string.profile_license),
            subtitle = stringResource(R.string.profile_responsible_use),
            icon = Icons.Rounded.Gavel,
            trailing = Icons.AutoMirrored.Rounded.OpenInNew,
            onClick = actions.openLicense,
        )
        Box(Modifier.heightIn(min = 16.dp))
    }

    state.pendingUpdate?.let { ReleaseUpdateDialog(release = it, onDismiss = actions.dismissUpdate) }

    if (state.languageDialogOpen) {
        AlbumSheet(onDismiss = actions.dismissLanguageDialog, title = stringResource(R.string.profile_select_language)) {
            state.languageOptions.forEach { (tag, name) ->
                AlbumOptionRow(
                    name,
                    selected = name == state.currentLanguageName,
                    onClick = { actions.chooseLanguage(tag) },
                )
            }
        }
    }
}

@Composable
private fun SettingsHeading(title: Int) {
    AlbumSectionTitle(
        stringResource(title),
        Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun AlbumDesignSelector(selected: AppDesign, onSelect: (AppDesign) -> Unit) {
    Text(
        stringResource(R.string.design_selector_title),
        style = MaterialTheme.typography.titleMedium,
        color = AlbumColors.Ink,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
    )
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppDesign.entries.forEach { design ->
            val isSelected = design == selected
            Column(
                Modifier
                    .weight(1f)
                    .clip(AlbumCorner)
                    .background(if (isSelected) AlbumColors.Ink else AlbumColors.Field)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(design) })
                    .heightIn(min = 72.dp)
                    .padding(horizontal = 4.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.size(24.dp)) {
                    if (isSelected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = AlbumColors.White)
                    }
                }
                Text(
                    stringResource(
                        when (design) {
                            AppDesign.Portada -> R.string.design_name_portada
                            AppDesign.Casete -> R.string.design_name_casete
                            AppDesign.Album -> R.string.design_name_album
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) AlbumColors.White else AlbumColors.Ink,
                    maxLines = 1,
                )
            }
        }
    }
}
