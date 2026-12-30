package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState
import com.imontalvodev.beatmybeat.ui.theme.rememberReducedMotionSetting

/** Biblioteca sin canciones: pedir permiso, esqueleto mientras escanea o invitación a descargar. */
@Composable
internal fun PortadaBibLibraryPlaceholder(state: PlayerUiState, actions: PlayerActions) {
    when {
        !state.library.hasAudioPermission -> PortadaBibMessage(
            icon = PortadaBibIcons.Note,
            title = stringResource(R.string.player_audio_permission_title),
            body = stringResource(R.string.player_audio_permission_body),
            button = stringResource(R.string.player_audio_permission_grant),
            onClick = actions.library.requestAudioPermission,
            modifier = Modifier.statusBarsPadding(),
        )
        state.library.syncing -> PortadaBibSkeleton()
        else -> PortadaBibMessage(
            icon = PortadaBibIcons.Download,
            title = stringResource(R.string.player_empty_library_title),
            body = stringResource(R.string.portada_bib_empty_body),
            button = stringResource(R.string.portada_bib_empty_cta),
            onClick = actions.library.openDownloader,
            modifier = Modifier.statusBarsPadding(),
        )
    }
}

@Composable
internal fun PortadaBibMessage(
    icon: ImageVector,
    title: String,
    body: String,
    button: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(48.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineLarge,
            color = scheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(body, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
        PortadaBibPillButton(button, onClick)
    }
}

@Composable
internal fun PortadaBibPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .widthIn(min = 96.dp)
            .background(if (enabled) scheme.primary else scheme.surfaceVariant, PortadaBibPill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) portadaBibOnAccent() else scheme.onSurfaceVariant,
        )
    }
}

/** La forma de la biblioteca mientras se escanea: mosaico y filas. */
@Composable
private fun PortadaBibSkeleton() {
    val alpha: State<Float>? = if (rememberReducedMotionSetting()) {
        null
    } else {
        rememberInfiniteTransition(label = "portada_skeleton").animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
            label = "portada_skeleton_alpha",
        )
    }
    val tone = MaterialTheme.colorScheme.surface
    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha?.value ?: 1f },
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.3f).background(tone))
        repeat(4) {
            Row(
                modifier = Modifier.padding(start = 20.dp, top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(50.dp).background(tone))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.width(180.dp).height(14.dp).background(tone))
                    Box(Modifier.width(110.dp).height(12.dp).background(tone))
                }
            }
        }
    }
}
