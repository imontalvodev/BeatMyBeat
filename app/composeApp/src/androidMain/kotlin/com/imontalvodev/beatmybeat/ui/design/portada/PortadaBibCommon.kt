package com.imontalvodev.beatmybeat.ui.design.portada

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.imontalvodev.beatmybeat.ui.design.rememberTrackArtwork
import com.imontalvodev.beatmybeat.ui.theme.currentBeatMyBeatThemeProfile
import com.imontalvodev.beatmybeat.ui.theme.isLight

/** Tono de hojas y barras: a medio camino entre el fondo y la superficie del tema. */
@Composable
internal fun portadaBibSheetColor(): Color {
    val scheme = MaterialTheme.colorScheme
    return scheme.surface.copy(alpha = 0.5f).compositeOver(scheme.background)
}

/** Texto e iconos sobre el acento: el fondo del tema si se lee, y si no el que calcula el tema. */
@Composable
internal fun portadaBibOnAccent(): Color {
    val scheme = MaterialTheme.colorScheme
    val a = scheme.primary.luminance()
    val b = scheme.background.luminance()
    val contrast = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    return if (contrast >= 4.5f) scheme.background else scheme.onPrimary
}

/**
 * Velo y texto sobre carátulas. No dependen de la carátula: el velo es siempre oscuro (el fondo en
 * temas oscuros, negro en los claros), así que el texto claro se lee hasta sobre una portada blanca.
 */
internal data class PortadaBibCoverColors(val scrim: Color, val text: Color, val textSoft: Color)

@Composable
internal fun portadaBibCoverColors(): PortadaBibCoverColors {
    val scheme = MaterialTheme.colorScheme
    return if (currentBeatMyBeatThemeProfile().isLight) {
        PortadaBibCoverColors(Color(0xFF141018), Color.White, Color(0xFFEDE8EF))
    } else {
        PortadaBibCoverColors(scheme.background, scheme.onSurface, scheme.onSurface.copy(alpha = 0.9f))
    }
}

internal fun portadaBibScrimBrush(scrim: Color, solidAt: Float = 0.55f): Brush = Brush.verticalGradient(
    0f to scrim.copy(alpha = 0f),
    solidAt to scrim.copy(alpha = 0.92f),
    1f to scrim.copy(alpha = 0.92f),
)

/** Iconos de trazo de las láminas. */
internal object PortadaBibIcons {
    private fun icon(vararg strokes: String, fill: String? = null, width: Float = 2f): ImageVector {
        val builder = ImageVector.Builder("portada", 24.dp, 24.dp, 24f, 24f)
        fill?.let {
            builder.addPath(
                addPathNodes(it),
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        strokes.forEach {
            builder.addPath(
                addPathNodes(it),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }

    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r} ${cy}a$r $r 0 1 0 ${r * 2} 0a$r $r 0 1 0 ${-r * 2} 0z"

    private const val HEART =
        "M12 19.5S4 15 4 9.3A4.3 4.3 0 0 1 12 7a4.3 4.3 0 0 1 8 2.3C20 15 12 19.5 12 19.5z"

    val Sort = icon("M7 5v14M4 16l3 3 3-3M14 7h6M14 12h4M14 17h2")
    val Shuffle = icon(
        "M3 7h3.5c5 0 6 10 11 10H21M3 17h3.5c1.6 0 2.8-1 3.8-2.4M13.7 9.4C14.7 8 15.9 7 17.5 7H21" +
            "M18.5 4.5L21 7l-2.5 2.5M18.5 14.5L21 17l-2.5 2.5",
    )
    val Play = icon(fill = "M8 5.2v13.6L19 12z")
    val Pause = icon("M8 5v14M16 5v14", width = 4f)
    val Next = icon("M18 6v12", fill = "M6 6v12l9-6z")
    val More = icon("M12 5.5v.01M12 12v.01M12 18.5v.01", width = 3.2f)
    val Note = icon("M9 18V6l10-2v12", circle(6.5f, 18f, 2.5f), circle(16.5f, 16f, 2.5f))
    val Search = icon(circle(11f, 11f, 6.5f), "M16 16l4.5 4.5")
    val Sliders = icon("M4 7h9M17 7h3M4 17h3M11 17h9", circle(15f, 7f, 2.2f), circle(9f, 17f, 2.2f))
    val Plus = icon("M12 5v14M5 12h14")
    val Close = icon("M6 6l12 12M18 6L6 18")
    val Back = icon("M19 12H5M11 6l-6 6 6 6")
    val Check = icon("M5 12.5l4.5 4.5L19 7.5")
    val Folder = icon("M4 18.5V6h5.5l2 2.5H20v10z")
    val Trash = icon("M5 7h14M9.5 7V4.5h5V7M7 7l1 12.5h8L17 7")
    val Heart = icon(HEART)
    val HeartFilled = icon(fill = HEART)
    val Queue = icon("M4 6h16M4 11h16M4 16h8M16 14.5v5l4-2.5z")
    val PlayNext = icon("M4 6h16M4 11h9M4 16h9M17 13v7M14 17l3 3 3-3")
    val AddToList = icon("M4 6h16M4 11h16M4 16h8M17 13v7M13.5 16.5h7")
    val RemoveFromList = icon("M4 6h16M4 11h16M4 16h8M14 16.5h7")
    val Edit = icon("M5 19l1-4L16 5l3 3L9 18zM14 7l3 3")
    val Photo = icon("M4 6h16v12H4zM4 16l5-5 5 5M13 14l3-3 4 4", circle(15f, 9.5f, 1.2f))
    val Up = icon("M12 19V5M6 11l6-6 6 6")
    val Down = icon("M12 5v14M6 13l6 6 6-6")
    val Download = icon("M12 4v11M7 11l5 5 5-5M5 20h14")
}

/** Botón redondo de icono; [filled] es el de acento. */
@Composable
internal fun PortadaBibIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    background: Color = Color.Transparent,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Fondo plano con una nota: lo que se ve cuando una canción no trae carátula. */
@Composable
internal fun PortadaBibPlaceholder(seed: String, modifier: Modifier = Modifier, iconSize: Dp = 24.dp) {
    val scheme = MaterialTheme.colorScheme
    val tones = listOf(
        scheme.surface,
        scheme.tertiary.copy(alpha = 0.55f).compositeOver(scheme.surface),
        scheme.primary.copy(alpha = 0.22f).compositeOver(scheme.surface),
    )
    Box(
        modifier = modifier.background(tones[Math.floorMod(seed.hashCode(), tones.size)]),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            PortadaBibIcons.Note,
            contentDescription = null,
            tint = scheme.onSurface.copy(alpha = 0.75f),
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Carátula de la canción decodificada a [size], o el marcador si no tiene. */
@Composable
internal fun PortadaBibCover(
    trackUri: String,
    size: Dp,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
) {
    val maxPx = with(LocalDensity.current) { size.roundToPx() }
    val bitmap = rememberTrackArtwork(trackUri, maxPx)
    val image = remember(bitmap) { bitmap?.asImageBitmap() }
    if (image != null) {
        Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        PortadaBibPlaceholder(trackUri, modifier, iconSize)
    }
}

/** Hoja inferior recta, del color de las hojas de las láminas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PortadaBibSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = portadaBibSheetColor(),
        shape = RectangleShape,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            content = content,
        )
    }
}

@Composable
internal fun PortadaBibSheetTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(bottom = 10.dp).semantics { heading() },
    )
}

@Composable
internal fun PortadaBibSheetRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    checked: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = tint)
            if (hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (checked) {
            Icon(
                PortadaBibIcons.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** Ventana a pantalla completa, de borde a borde y con los iconos del sistema que pide el tema. */
@Composable
internal fun PortadaBibFullScreenDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val light = currentBeatMyBeatThemeProfile().isLight
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            window.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
            )
            // La ventana de un diálogo se queda bajo las barras del sistema si no se pide lo contrario.
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.attributes = window.attributes.apply {
                    fitInsetsTypes = 0
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                }
            }
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = light
                isAppearanceLightNavigationBars = light
            }
        }
        Box(modifier = Modifier.fillMaxSize()) { content() }
    }
}

internal val PortadaBibPill = RoundedCornerShape(50)
