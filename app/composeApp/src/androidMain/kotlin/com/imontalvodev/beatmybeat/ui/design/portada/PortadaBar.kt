package com.imontalvodev.beatmybeat.ui.design.portada

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.download.ActiveDownloadUiState
import com.imontalvodev.beatmybeat.ui.design.AppRoutes
import com.imontalvodev.beatmybeat.ui.design.BarActions
import com.imontalvodev.beatmybeat.ui.design.BarUiState
import com.imontalvodev.beatmybeat.ui.design.DesignTheme
import com.imontalvodev.beatmybeat.ui.design.SystemBarStyle
import com.imontalvodev.beatmybeat.ui.feature.player.rememberMiniPlayer
import com.imontalvodev.beatmybeat.ui.theme.Motion
import com.imontalvodev.beatmybeat.ui.theme.isLight
import com.imontalvodev.beatmybeat.ui.theme.overallFraction

@Composable
internal fun PortadaBottomBar(state: BarUiState, actions: BarActions) {
    // En Descargar ya hay una sección «En curso»: la barra global sería un duplicado.
    val showDownload = state.activeDownload != null && !state.playerImmersive &&
        state.currentRoute != AppRoutes.DOWNLOAD
    Column(modifier = Modifier.fillMaxWidth()) {
        PortadaBibBarSlot(showDownload) {
            state.lastDownload?.let { download ->
                // Sin la navegación debajo, esta barra es la que respeta la del sistema.
                PortadaBibDownloadBar(
                    download = download,
                    onOpen = { actions.navigate(AppRoutes.DOWNLOAD) },
                    onCancel = actions.cancelDownload,
                    modifier = Modifier
                        .background(portadaBibSheetColor())
                        .then(if (state.showNavigation) Modifier else Modifier.navigationBarsPadding()),
                )
            }
        }
        // En Biblioteca el mini reproductor lo pinta la propia biblioteca.
        PortadaBibBarSlot(
            state.hasPlayback && state.showNavigation && state.currentRoute != AppRoutes.LIBRARY,
        ) {
            PortadaBibGlobalMiniPlayer(onOpen = { actions.navigate(AppRoutes.LIBRARY) })
        }
        PortadaBibBarSlot(state.showNavigation) {
            PortadaBibNavigation(state.currentRoute, actions.navigate)
        }
    }
}

@Composable
private fun PortadaBibBarSlot(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(Motion.LAYOUT)) + fadeIn(tween(Motion.STANDARD)),
        exit = shrinkVertically(tween(Motion.LAYOUT)) + fadeOut(tween(Motion.QUICK)),
    ) { content() }
}

@Composable
private fun PortadaBibGlobalMiniPlayer(onOpen: () -> Unit) {
    val model = rememberMiniPlayer(onOpen)
    PortadaBibMiniPlayer(
        title = model.title,
        artist = model.artist,
        isPlaying = model.isPlaying,
        progress = { model.progress },
        progressDescription = model.progressAccessibilityLabel,
        onTogglePlay = model.togglePlay,
        onNext = model.next,
        onOpen = model.open,
    )
}

/** Mini reproductor de Portada, el mismo en Biblioteca y en el resto de pestañas. */
@Composable
internal fun PortadaBibMiniPlayer(
    title: String?,
    artist: String,
    isPlaying: Boolean,
    /** Se lee al dibujar, para que el avance no recomponga nada. */
    progress: () -> Float,
    progressDescription: String?,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpen: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val track = scheme.onSurface.copy(alpha = 0.18f)
    val currentOpen by rememberUpdatedState(onOpen)
    val shownTitle = title ?: stringResource(R.string.player_no_song)
    val openDescription = stringResource(R.string.portada_bib_open_player, shownTitle)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(scheme.background)
            .pointerInput(Unit) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = { if (dragged < -24.dp.toPx()) currentOpen() },
                ) { _, amount -> dragged += amount }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .semantics { progressDescription?.let { contentDescription = it } }
                .drawBehind {
                    drawRect(track)
                    drawRect(accent, size = Size(size.width * progress().coerceIn(0f, 1f), size.height))
                },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 61.dp)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClickLabel = openDescription, role = Role.Button, onClick = onOpen)
                    .padding(start = 20.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    shownTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (artist.isNotBlank()) {
                    Text(
                        artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            PortadaBibIconButton(
                icon = if (isPlaying) PortadaBibIcons.Pause else PortadaBibIcons.Play,
                description = stringResource(
                    if (isPlaying) R.string.portada_bib_pause else R.string.player_play,
                ),
                onClick = onTogglePlay,
                size = 52.dp,
                iconSize = 28.dp,
            )
            PortadaBibIconButton(
                icon = PortadaBibIcons.Next,
                description = stringResource(R.string.player_next_cd),
                onClick = onNext,
            )
        }
    }
}

private data class PortadaBibTab(val route: String, val label: Int, val icon: ImageVector)

private val PortadaBibTabs = listOf(
    PortadaBibTab(AppRoutes.LIBRARY, R.string.nav_player, PortadaBibIcons.Note),
    PortadaBibTab(AppRoutes.DOWNLOAD, R.string.portada_bib_nav_search, PortadaBibIcons.Search),
    PortadaBibTab(AppRoutes.SETTINGS, R.string.nav_profile, PortadaBibIcons.Sliders),
)

@Composable
private fun PortadaBibNavigation(currentRoute: String?, onSelect: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(scheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .selectableGroup(),
    ) {
        PortadaBibTabs.forEach { tab ->
            val selected = currentRoute == tab.route
            val tint = if (selected) scheme.primary else scheme.onSurfaceVariant
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 60.dp)
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { if (!selected) onSelect(tab.route) },
                    )
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            ) {
                Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                Text(
                    stringResource(tab.label),
                    style = MaterialTheme.typography.labelSmall,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // La pestaña activa no se distingue solo por el color.
                Box(
                    Modifier
                        .width(20.dp)
                        .height(3.dp)
                        .background(if (selected) tint else Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun PortadaBibDownloadBar(
    download: ActiveDownloadUiState,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val fraction = download.overallFraction()
    val total = download.batchTotal ?: 0
    val phase = download.phase.ifBlank { stringResource(R.string.download_processing) }
    val detail = if (download.isBatch && total > 0) {
        "${(download.batchDone ?: 0) + download.batchFailed}/$total  $phase"
    } else {
        phase
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClick = onOpen)
                    .heightIn(min = 56.dp)
                    .padding(start = 20.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    PortadaBibIcons.Download,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        download.title.ifBlank { stringResource(R.string.download_song_title) },
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            PortadaBibIconButton(
                icon = PortadaBibIcons.Close,
                description = stringResource(R.string.download_cancel),
                onClick = onCancel,
            )
        }
        // Sin porcentaje la barra queda vacía: la fase de arriba ya dice que sigue en marcha.
        val track = scheme.onSurface.copy(alpha = 0.18f)
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(3.dp)
                .drawBehind {
                    drawRect(track)
                    drawRect(accent, size = Size(size.width * (fraction ?: 0f), size.height))
                },
        )
    }
}

@Composable
internal fun PortadaStatusBarBackground(route: String?, playerImmersive: Boolean, modifier: Modifier) {
    if (!portadaDrawsBehindStatusBar(route, playerImmersive)) {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.background))
    }
}

/** Biblioteca y reproductor pintan fotos bajo la barra de estado; cada pantalla añade su margen. */
internal fun portadaDrawsBehindStatusBar(route: String?, playerImmersive: Boolean): Boolean =
    route == AppRoutes.LIBRARY

/** La biblioteca pone un velo del color del fondo tras la barra, así que mandan los del tema. */
internal fun portadaSystemBars(theme: DesignTheme, route: String?, playerImmersive: Boolean): SystemBarStyle =
    SystemBarStyle(theme.profile.isLight, theme.profile.isLight)
