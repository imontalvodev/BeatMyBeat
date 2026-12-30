package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsActions
import com.imontalvodev.beatmybeat.ui.feature.profile.SettingsUiState
import com.imontalvodev.beatmybeat.ui.theme.BeatMyBeatThemeProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PortadaSetTheme(state: SettingsUiState, actions: SettingsActions) {
    Column(Modifier.fillMaxWidth()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PortadaSetSwatch(
                profile = PortadaProfile,
                name = stringResource(R.string.portada_des_theme_design),
                selected = state.usingDesignPalette,
                onClick = actions.useDesignPalette,
            )
            state.profiles.forEach { profile ->
                PortadaSetSwatch(
                    profile = profile,
                    name = profile.name,
                    selected = !state.usingDesignPalette && profile.id == state.activeProfileId,
                    onClick = { actions.selectProfile(profile.id) },
                )
            }
        }
        listOf(
            R.string.profile_customize_background to actions.customizeBackground,
            R.string.profile_customize_text to actions.customizeText,
        ).forEach { (label, onClick) ->
            TextButton(onClick = onClick, modifier = Modifier.padding(start = 8.dp).heightIn(min = 48.dp)) {
                Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Muestra del tema: su fondo con un punto de su acento; la elegida lleva anillo y marca. */
@Composable
private fun PortadaSetSwatch(
    profile: BeatMyBeatThemeProfile,
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(profile.backgroundBottom)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(24.dp).clip(CircleShape).background(profile.primary),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(Icons.Outlined.Check, null, tint = profile.backgroundBottom, modifier = Modifier.size(18.dp))
                }
            }
        }
        Text(
            name,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
