package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerActions
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerUiState

/** Tarjeta de papel sobre la balda, con una tecla opcional. */
@Composable
internal fun ShelfCard(
    title: String,
    body: String?,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .padding(20.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(if (color == Color.Unspecified) CaseteColors.Paper else color)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = CaseteTypography.headlineSmall, color = CaseteColors.Brown, textAlign = TextAlign.Center)
        if (body != null) {
            Text(body, style = CaseteTypography.bodyLarge, color = CaseteColors.Muted, textAlign = TextAlign.Center)
        }
        if (action != null) {
            CaseteKey(
                label = action,
                onClick = onAction,
                color = KeyColor.Red,
                height = 52.dp,
                travel = 4.dp,
                shadow = CaseteColors.Brown.copy(alpha = 0.45f),
                labelSize = 17.sp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Biblioteca sin canciones: permiso, carga o invitación a descargar. */
@Composable
internal fun LibraryPlaceholder(state: PlayerUiState, actions: PlayerActions, modifier: Modifier) {
    Column(modifier.fillMaxSize().background(CaseteColors.BrownShelf)) {
        YellowHeader {
            ScreenTitle(
                stringResource(R.string.casete_library_title),
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            when {
                !state.library.hasAudioPermission -> ShelfCard(
                    title = stringResource(R.string.player_audio_permission_title),
                    body = stringResource(R.string.player_audio_permission_body),
                    action = stringResource(R.string.player_audio_permission_grant),
                    onAction = actions.library.requestAudioPermission,
                )
                state.library.syncing -> TapeSkeleton()
                else -> ShelfCard(
                    title = stringResource(R.string.player_empty_library_title),
                    body = stringResource(R.string.player_empty_library_body),
                    action = stringResource(R.string.player_empty_library_cta),
                    onAction = actions.library.openDownloader,
                )
            }
        }
    }
}

/** Huecos de cinta mientras se carga; quietos a propósito. */
@Composable
internal fun TapeSkeleton(rows: Int = 6) {
    val loading = stringResource(R.string.casete_loading)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, start = 16.dp, end = 12.dp)
            .semantics { contentDescription = loading },
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        repeat(rows) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(CaseteColors.Cream.copy(alpha = 0.18f)),
            )
        }
    }
}
