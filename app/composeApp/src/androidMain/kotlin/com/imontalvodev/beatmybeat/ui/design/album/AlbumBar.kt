package com.imontalvodev.beatmybeat.ui.design.album

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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

@Composable
internal fun AlbumBottomBar(state: BarUiState, actions: BarActions) {
    val enter = expandVertically(tween(Motion.LAYOUT)) + fadeIn(tween(Motion.STANDARD))
    val exit = shrinkVertically(tween(Motion.LAYOUT)) + fadeOut(tween(Motion.QUICK))
    Column(Modifier.background(AlbumColors.White)) {
        AnimatedVisibility(
            visible = state.activeDownload != null && !state.playerImmersive &&
                state.currentRoute != AppRoutes.DOWNLOAD,
            enter = enter,
            exit = exit,
        ) {
            state.lastDownload?.let { download ->
                // Fuera de las pestañas principales no hay navegación que absorba el borde inferior.
                Column(if (state.showNavigation) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                    HorizontalDivider(color = AlbumColors.Divider)
                    AlbumDownloadStrip(
                        download = download,
                        queued = state.queuedDownloads,
                        onOpen = { actions.navigate(AppRoutes.DOWNLOAD) },
                        onCancel = actions.cancelDownload,
                    )
                }
            }
        }
        // Biblioteca pinta su propio mini reproductor.
        AnimatedVisibility(
            visible = state.hasPlayback && state.showNavigation && state.currentRoute != AppRoutes.LIBRARY,
            enter = enter,
            exit = exit,
        ) {
            val model = rememberMiniPlayer(onOpenPlayer = { actions.navigate(AppRoutes.LIBRARY) })
            AlbumMiniPlayer(
                title = model.title,
                artist = model.artist,
                isPlaying = model.isPlaying,
                artwork = model.artwork,
                progress = { model.progress },
                progressLabel = model.progressAccessibilityLabel,
                onTogglePlay = model.togglePlay,
                onNext = model.next,
                onOpen = model.open,
            )
        }
        AnimatedVisibility(visible = state.showNavigation, enter = enter, exit = exit) {
            AlbumTabs(state.currentRoute, actions.navigate)
        }
    }
}

@Composable
private fun AlbumTabs(currentRoute: String?, onSelect: (String) -> Unit) {
    val tabs = listOf(
        Triple(AppRoutes.LIBRARY, R.string.nav_player, Icons.Rounded.MusicNote),
        Triple(AppRoutes.DOWNLOAD, R.string.nav_download, Icons.Rounded.Download),
        Triple(AppRoutes.SETTINGS, R.string.nav_profile, Icons.Rounded.Tune),
    )
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .selectableGroup(),
    ) {
        tabs.forEach { (route, label, icon) ->
            val selected = currentRoute == route
            val color = if (selected) AlbumColors.Red else AlbumColors.Muted
            Column(
                Modifier
                    .weight(1f)
                    .selectable(selected = selected, role = Role.Tab, onClick = { if (!selected) onSelect(route) })
                    .heightIn(min = 60.dp)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/** «Cancelar» corta todo: si hay más en cola, el texto lo dice. */
@Composable
private fun AlbumDownloadStrip(
    download: ActiveDownloadUiState,
    queued: Int,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
) {
    val fraction = download.albumFraction()
    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                val h = 4.dp.toPx()
                drawRect(AlbumColors.Divider, topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - h), size = Size(size.width, h))
                drawRect(
                    AlbumColors.Red,
                    topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - h),
                    size = Size(size.width * (fraction ?: 0f), h),
                )
            },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .selectable(selected = false, role = Role.Button, onClick = onOpen)
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    download.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = AlbumColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = fraction?.let { "${(it * 100).toInt()} %" } ?: download.phase,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlbumColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onCancel) {
                Text(
                    stringResource(
                        if (queued > 0 || download.isBatch) R.string.album_cancel_all else R.string.download_cancel,
                    ),
                    color = AlbumColors.RedDeep,
                )
            }
        }
    }
}

/** Avance 0..1 de lo que hay en marcha, o null si todavía no se sabe. */
internal fun ActiveDownloadUiState.albumFraction(): Float? {
    if (!isBatch) return fileFraction?.coerceIn(0f, 1f)
    val total = batchTotal ?: 0
    if (total <= 0) return null
    return (((batchDone ?: 0) + (fileFraction ?: 0f)) / total).coerceIn(0f, 1f)
}

/** Biblioteca (lista y portadas) gestiona ella el margen de la barra de estado. */
@Composable
internal fun AlbumStatusBarBackground(route: String?, playerImmersive: Boolean, modifier: Modifier) {
    if (!albumDrawsBehindStatusBar(route, playerImmersive)) {
        Box(modifier.windowInsetsTopHeight(WindowInsets.statusBars).background(AlbumColors.White))
    }
}

internal fun albumDrawsBehindStatusBar(route: String?, playerImmersive: Boolean): Boolean =
    route == AppRoutes.LIBRARY || playerImmersive

/** Iconos siempre oscuros: sobre portadas, cada pantalla pone debajo un velo claro. */
internal fun albumSystemBars(theme: DesignTheme, route: String?, playerImmersive: Boolean): SystemBarStyle =
    SystemBarStyle(darkStatusIcons = true, darkNavigationIcons = true)
