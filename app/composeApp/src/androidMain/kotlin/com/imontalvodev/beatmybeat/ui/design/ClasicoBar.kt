package com.imontalvodev.beatmybeat.ui.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.GlobalMiniPlayer
import com.imontalvodev.beatmybeat.ui.theme.DownloadStatusBar
import com.imontalvodev.beatmybeat.ui.theme.Motion
import com.imontalvodev.beatmybeat.ui.theme.Radius
import com.imontalvodev.beatmybeat.ui.theme.Spacing

@Composable
internal fun ClasicoBottomBar(state: BarUiState, actions: BarActions) {
    Column {
        AnimatedVisibility(
            // En Descargar ya hay una sección «En curso»: la barra global sería un duplicado.
            visible = state.activeDownload != null && !state.playerImmersive &&
                state.currentRoute != AppRoutes.DOWNLOAD,
            enter = expandVertically(tween(Motion.LAYOUT)) + fadeIn(tween(Motion.STANDARD)),
            exit = shrinkVertically(tween(Motion.LAYOUT)) + fadeOut(tween(Motion.QUICK)),
        ) {
            state.lastDownload?.let { download ->
                DownloadStatusBar(
                    download = download,
                    onOpen = { actions.navigate(AppRoutes.DOWNLOAD) },
                    onCancel = actions.cancelDownload,
                )
            }
        }
        // Biblioteca pinta su propio mini reproductor (con carátula de la biblioteca);
        // en el resto de pestañas se muestra este, leído del servicio.
        AnimatedVisibility(
            visible = state.hasPlayback && state.showNavigation && state.currentRoute != AppRoutes.LIBRARY,
            enter = expandVertically(tween(Motion.LAYOUT)) + fadeIn(tween(Motion.STANDARD)),
            exit = shrinkVertically(tween(Motion.LAYOUT)) + fadeOut(tween(Motion.QUICK)),
        ) {
            GlobalMiniPlayer(onOpenPlayer = { actions.navigate(AppRoutes.LIBRARY) })
        }
        AnimatedVisibility(
            visible = state.showNavigation,
            enter = expandVertically(tween(Motion.LAYOUT)) + fadeIn(tween(Motion.STANDARD)),
            exit = shrinkVertically(tween(Motion.LAYOUT)) + fadeOut(tween(Motion.QUICK)),
        ) {
            AppNavigationBar(
                currentRoute = state.currentRoute,
                onSelect = actions.navigate,
            )
        }
    }
}

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
)

// Orden del lienzo «Charca»: Analizar · Biblioteca · Perfil. Se arranca en Biblioteca.
private val NAV_TABS = listOf(
    NavTab(AppRoutes.DOWNLOAD, R.string.nav_download, Icons.Filled.Download, Icons.Outlined.Download),
    NavTab(AppRoutes.LIBRARY, R.string.nav_player, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
    NavTab(AppRoutes.SETTINGS, R.string.nav_profile, Icons.Filled.Settings, Icons.Outlined.Settings),
)

/**
 * Barra de navegación «Charca»: píldora flotante con las esquinas totalmente redondeadas; la
 * pestaña activa se marca con un relleno tenue del acento y su etiqueta en negrita.
 */
@Composable
private fun AppNavigationBar(
    currentRoute: String?,
    onSelect: (String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = Spacing.md, vertical = Spacing.md),
        shape = RoundedCornerShape(Radius.pill),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            NAV_TABS.forEach { tab ->
                val selected = currentRoute == tab.route
                val tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { if (!selected) onSelect(tab.route) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
