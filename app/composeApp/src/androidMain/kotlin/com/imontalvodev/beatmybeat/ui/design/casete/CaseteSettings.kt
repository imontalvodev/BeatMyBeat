package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.design.AppDesign
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsActions
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsUiState
import com.imontalvodev.beatmybeat.ui.feature.update.ReleaseUpdateDialog

@Composable
internal fun CaseteSettings(state: SettingsUiState, actions: SettingsActions, modifier: Modifier) {
    Column(
        modifier.fillMaxSize().background(CaseteColors.BrownShelf),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        YellowHeader {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp)) {
                ScreenTitle(stringResource(R.string.nav_profile))
                if (!isShortScreen()) {
                    Text(
                        stringResource(R.string.profile_about_version, state.versionName),
                        style = CaseteTypography.titleMedium,
                        color = CaseteColors.Brown,
                    )
                }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DesignCard(state, actions)
                LibraryCard(state, actions)
                GeneralCard(state, actions)
                AboutCard(actions)
            }
        }
    }

    state.pendingUpdate?.let { ReleaseUpdateDialog(release = it, onDismiss = actions.dismissUpdate) }
    if (state.languageDialogOpen) LanguageDialog(state, actions)
}

/** Inserto de papel con su encabezado. */
@Composable
private fun Insert(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(CaseteColors.Paper)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            title,
            style = CaseteTypography.titleLarge,
            color = CaseteColors.RedDeep,
            modifier = Modifier.padding(bottom = 6.dp).semantics { heading() },
        )
        content()
    }
}

@Composable
private fun DesignCard(state: SettingsUiState, actions: SettingsActions) {
    Insert(stringResource(R.string.design_selector_title)) {
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                AppDesign.Portada to R.string.design_name_portada,
                AppDesign.Casete to R.string.design_name_casete,
                AppDesign.Album to R.string.design_name_album,
            ).forEach { (design, name) ->
                CaseteKey(
                    label = stringResource(name),
                    onClick = { actions.selectDesign(design) },
                    selected = state.design == design,
                    height = 56.dp,
                    travel = 4.dp,
                    shadow = CaseteColors.Brown.copy(alpha = 0.45f),
                    labelSize = 17.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Text(
            stringResource(R.string.casete_settings_color_note),
            style = CaseteTypography.bodyMedium,
            color = CaseteColors.Muted,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun LibraryCard(state: SettingsUiState, actions: SettingsActions) {
    Insert(stringResource(R.string.settings_section_library)) {
        SettingsRow(
            stringResource(R.string.profile_song_location),
            state.storageLocationLabel,
            actions.pickStorageLocation,
        )
        Rule()
        SettingsRow(
            stringResource(R.string.profile_open_song_folder),
            stringResource(R.string.profile_open_file_explorer),
            actions.openStorageFolder,
        )
    }
}

@Composable
private fun GeneralCard(state: SettingsUiState, actions: SettingsActions) {
    Insert(stringResource(R.string.settings_section_general)) {
        SettingsRow(
            stringResource(R.string.profile_change_language),
            state.currentLanguageName,
            actions.showLanguageDialog,
        )
        Rule()
        SettingsRow(
            stringResource(R.string.profile_android_auto),
            stringResource(R.string.profile_android_auto_hint),
            actions.openAndroidAuto,
        )
        Rule()
        SettingsRow(
            stringResource(R.string.profile_check_updates),
            stringResource(
                if (state.checkingUpdates) {
                    R.string.profile_check_updates_running
                } else {
                    R.string.profile_check_updates_hint
                },
            ),
            actions.checkForUpdates,
            busy = state.checkingUpdates,
        )
    }
}

@Composable
private fun AboutCard(actions: SettingsActions) {
    Insert(stringResource(R.string.settings_section_about)) {
        SettingsRow(stringResource(R.string.profile_source_code), null, actions.openSourceCode)
        Rule()
        SettingsRow(stringResource(R.string.profile_privacy_policy), null, actions.openPrivacyPolicy)
        Rule()
        SettingsRow(stringResource(R.string.profile_license), null, actions.openLicense)
        Text(
            stringResource(R.string.profile_responsible_use),
            style = CaseteTypography.bodyMedium,
            color = CaseteColors.Muted,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun Rule() = HorizontalDivider(thickness = 2.dp, color = CaseteColors.Ruled)

@Composable
private fun SettingsRow(title: String, subtitle: String?, onClick: () -> Unit, busy: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = CaseteTypography.titleMedium, color = CaseteColors.Brown)
            if (subtitle != null) Text(subtitle, style = CaseteTypography.bodyMedium, color = CaseteColors.Muted)
        }
        Box {
            if (busy) {
                CircularProgressIndicator(color = CaseteColors.RedDeep, strokeWidth = 2.dp)
            } else {
                Icon(CaseteIcons.Forward, contentDescription = null, tint = CaseteColors.Brown)
            }
        }
    }
}

@Composable
private fun LanguageDialog(state: SettingsUiState, actions: SettingsActions) {
    CaseteDialog(
        title = stringResource(R.string.profile_select_language),
        onDismiss = actions.dismissLanguageDialog,
        buttons = { DialogKey(stringResource(R.string.common_cancel), actions.dismissLanguageDialog) },
    ) {
        Column(Modifier.selectableGroup()) {
            state.languageOptions.forEach { (tag, name) ->
                val selected = name == state.currentLanguageName
                Row(
                    Modifier
                        .fillMaxWidth()
                        .selectable(selected = selected, role = Role.RadioButton) { actions.chooseLanguage(tag) }
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        name,
                        style = CaseteTypography.bodyLarge,
                        color = CaseteColors.Brown,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) Icon(CaseteIcons.Check, contentDescription = null, tint = CaseteColors.RedDeep)
                }
                Rule()
            }
        }
    }
}
