package com.imontalvodev.beatmybeat.ui.design.casete

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/** Ventana a pantalla completa, de borde a borde, con sus propios iconos de barra. */
@Composable
internal fun CaseteFullScreen(
    onDismiss: () -> Unit,
    darkStatusIcons: Boolean = true,
    darkNavigationIcons: Boolean = false,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        SideEffect {
            window ?: return@SideEffect
            window.setLayout(
                android.view.WindowManager.LayoutParams.MATCH_PARENT,
                android.view.WindowManager.LayoutParams.MATCH_PARENT,
            )
            window.setDimAmount(0f)
            // Sin esto la ventana del diálogo empieza bajo la barra de estado y queda una franja negra.
            window.setBackgroundDrawableResource(android.R.color.transparent)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val attributes = window.attributes
                if (attributes.fitInsetsTypes != 0) {
                    attributes.fitInsetsTypes = 0
                    window.attributes = attributes
                }
            } else {
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
            }
            // El tema de diálogo pinta las barras de negro; deben verse los colores de la pantalla.
            // Sin esta marca el sistema ignora los colores y deja la barra de estado en negro.
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            @Suppress("DEPRECATION")
            run {
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = darkStatusIcons
                isAppearanceLightNavigationBars = darkNavigationIcons
            }
        }
        content()
    }
}

/** Diálogo como un inserto impreso: papel, texto y teclas. */
@Composable
internal fun CaseteDialog(
    title: String,
    onDismiss: () -> Unit,
    buttons: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(CaseteColors.Paper)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                title,
                style = CaseteTypography.headlineSmall,
                color = CaseteColors.Brown,
                modifier = Modifier.semantics { heading() },
            )
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                buttons()
            }
        }
    }
}

@Composable
internal fun DialogKey(label: String, onClick: () -> Unit, color: KeyColor = KeyColor.Cream, enabled: Boolean = true) {
    CaseteKey(
        label = label,
        onClick = onClick,
        color = color,
        enabled = enabled,
        height = 48.dp,
        travel = 4.dp,
        shadow = CaseteColors.Brown.copy(alpha = 0.45f),
        labelSize = 16.sp,
        modifier = Modifier.widthIn(min = 104.dp, max = 220.dp),
    )
}

@Composable
internal fun DialogText(text: String) {
    Text(text, style = CaseteTypography.bodyLarge, color = CaseteColors.Brown)
}

/** Campo sobre papel; lo escrito va en letra a mano solo si es un nombre o un título. */
@Composable
internal fun PaperField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    handwritten: Boolean = false,
    error: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    outlined: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val style = if (handwritten) {
        HandTitle.copy(fontSize = 20.sp, lineHeight = 26.sp)
    } else {
        TextStyle(fontFamily = BarlowSemiCondensed, fontSize = 18.sp, color = CaseteColors.Brown)
    }
    val border = when {
        error -> CaseteColors.RedDeep
        outlined -> CaseteColors.Muted
        else -> Color.Transparent
    }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(CaseteColors.RedDeep),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        modifier = modifier.semantics { contentDescription = label },
        decorationBox = { inner ->
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(CaseteColors.Paper)
                    .border(2.dp, border, RoundedCornerShape(4.dp))
                    .heightIn(min = 56.dp)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    if (value.isEmpty()) {
                        Text(label, style = CaseteTypography.bodyLarge, color = CaseteColors.Muted)
                    }
                    inner()
                }
                trailing?.invoke()
            }
        },
    )
}

@Composable
internal fun CaseteMenu(expanded: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = CaseteColors.Paper,
        shape = RoundedCornerShape(6.dp),
        content = content,
    )
}

@Composable
internal fun CaseteMenuItem(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    selected: Boolean = false,
) {
    val tint = if (destructive) CaseteColors.RedDeep else CaseteColors.Brown
    DropdownMenuItem(
        text = { Text(text, style = CaseteTypography.bodyLarge, color = tint) },
        onClick = onClick,
        leadingIcon = icon?.let { { Icon(it, contentDescription = null, tint = tint) } },
        trailingIcon = if (selected) {
            { Icon(CaseteIcons.Check, contentDescription = null, tint = tint) }
        } else {
            null
        },
    )
}
