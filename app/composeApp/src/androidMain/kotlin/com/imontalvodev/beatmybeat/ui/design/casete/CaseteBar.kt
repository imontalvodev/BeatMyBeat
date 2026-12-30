package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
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

@Composable
internal fun CaseteBottomBar(state: BarUiState, actions: BarActions) {
    Column(
        modifier = Modifier.fillMaxWidth().background(CaseteColors.Brown),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Descargar ya pinta su propio «En curso».
        val download = state.activeDownload
        if (download != null && !state.playerImmersive && state.currentRoute != AppRoutes.DOWNLOAD) {
            DownloadDisplay(
                download = download,
                queued = state.queuedDownloads,
                onOpen = { actions.navigate(AppRoutes.DOWNLOAD) },
                onCancel = actions.cancelDownload,
            )
        }
        if (state.showNavigation) {
            if (state.hasPlayback && state.currentRoute != AppRoutes.LIBRARY) {
                GlobalMini { actions.navigate(AppRoutes.LIBRARY) }
            }
            NavigationKeys(state.currentRoute, actions.navigate)
        } else {
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun GlobalMini(onOpenPlayer: () -> Unit) {
    val model = rememberMiniPlayer(onOpenPlayer)
    MiniDisplay(
        title = model.title,
        artist = model.artist,
        isPlaying = model.isPlaying,
        progress = { model.progress },
        onOpen = model.open,
        onTogglePlay = model.togglePlay,
        onNext = model.next,
        modifier = Modifier.widthIn(max = 620.dp).padding(start = 16.dp, end = 16.dp, top = 12.dp),
    )
}

@Composable
private fun NavigationKeys(currentRoute: String?, navigate: (String) -> Unit) {
    val tabs = listOf(
        Triple(AppRoutes.LIBRARY, R.string.nav_player, CaseteIcons.Note),
        Triple(AppRoutes.DOWNLOAD, R.string.nav_download, CaseteIcons.Download),
        Triple(AppRoutes.SETTINGS, R.string.nav_profile, CaseteIcons.Sliders),
    )
    val short = isShortScreen()
    Row(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .widthIn(max = 620.dp)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = if (short) 8.dp else 14.dp, bottom = if (short) 2.dp else 8.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        tabs.forEach { (route, label, icon) ->
            val selected = currentRoute == route
            CaseteKey(
                label = stringResource(label),
                icon = icon.takeUnless { short },
                selected = selected,
                onClick = { if (!selected) navigate(route) },
                height = if (short) 44.dp else 68.dp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DownloadDisplay(
    download: ActiveDownloadUiState,
    queued: Int,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
) {
    val fraction = downloadFraction(download)
    Row(
        modifier = Modifier
            .widthIn(max = 620.dp)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(CaseteColors.Black)
            .clickable(onClick = onOpen)
            .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                download.title.ifBlank { stringResource(R.string.download_song_title) },
                style = CaseteTypography.titleMedium,
                color = CaseteColors.YellowLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                download.phase.ifBlank { stringResource(R.string.download_processing) },
                style = CaseteTypography.bodyMedium,
                color = CaseteColors.MutedOnDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            CaseteProgress(fraction, Modifier.fillMaxWidth())
        }
        val cancelsMore = download.isBatch || queued > 0
        Box {
            CaseteIconButton(
                icon = CaseteIcons.Close,
                description = stringResource(
                    if (cancelsMore) R.string.casete_cancel_all_cd else R.string.download_cancel,
                ),
                onClick = onCancel,
                tint = CaseteColors.YellowLight,
            )
        }
    }
}

@Composable
internal fun CaseteProgress(fraction: Float?, modifier: Modifier = Modifier, track: Color = CaseteColors.Track) {
    if (fraction == null) {
        LinearProgressIndicator(modifier = modifier, color = CaseteColors.YellowLight, trackColor = track)
    } else {
        LinearProgressIndicator(
            progress = { fraction },
            modifier = modifier,
            color = CaseteColors.YellowLight,
            trackColor = track,
            drawStopIndicator = {},
        )
    }
}

/** Apaisado en un móvil: las cabeceras y las teclas se compactan. */
@Composable
internal fun isShortScreen(): Boolean = LocalConfiguration.current.screenHeightDp < 500

/** Avance total de la descarga activa (del lote si lo es). */
internal fun downloadFraction(download: ActiveDownloadUiState): Float? {
    if (!download.isBatch) return download.fileFraction
    val total = download.batchTotal ?: 0
    if (total <= 0) return null
    val done = (download.batchDone ?: 0) + download.batchFailed
    return ((done + (download.fileFraction ?: 0f)) / total).coerceIn(0f, 1f)
}

/** Franja bajo la barra de estado: del color de la cabecera de cada pantalla. */
@Composable
internal fun CaseteStatusBarBackground(route: String?, playerImmersive: Boolean, modifier: Modifier) {
    val red = route == AppRoutes.DOWNLOAD && !playerImmersive
    Box(modifier.background(if (red) CaseteColors.Red else CaseteColors.Yellow))
}

/** Las cabeceras de las pestañas suben hasta arriba y gestionan su margen. */
internal fun caseteDrawsBehindStatusBar(route: String?, playerImmersive: Boolean): Boolean =
    playerImmersive || route in AppRoutes.TOP_LEVEL

internal fun caseteSystemBars(theme: DesignTheme, route: String?, playerImmersive: Boolean): SystemBarStyle =
    SystemBarStyle(
        darkStatusIcons = playerImmersive || route != AppRoutes.DOWNLOAD,
        darkNavigationIcons = false,
    )
