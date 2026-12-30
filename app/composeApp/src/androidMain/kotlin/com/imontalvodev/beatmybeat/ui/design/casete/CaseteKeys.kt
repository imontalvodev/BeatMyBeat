package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

internal enum class KeyColor(val face: Color, val ink: Color) {
    Cream(CaseteColors.Cream, CaseteColors.Brown),
    Red(CaseteColors.Red, Color.White),
    Latched(CaseteColors.YellowLight, CaseteColors.Brown),
    Dark(CaseteColors.Brown, Color.White),
}

private val KeyShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 8.dp, bottomEnd = 8.dp)

/**
 * Tecla de casete: se hunde al pulsarla y se queda hundida si está enclavada ([latched]).
 * [checked] la anuncia como conmutador y [selected] como opción de un grupo.
 */
@Composable
internal fun CaseteKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: KeyColor = KeyColor.Cream,
    latched: Boolean = false,
    selected: Boolean? = null,
    checked: Boolean? = null,
    enabled: Boolean = true,
    height: Dp = 72.dp,
    travel: Dp = 6.dp,
    shadow: Color = CaseteColors.Black,
    labelSize: TextUnit = 13.sp,
    description: String? = null,
    state: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val down = latched || selected == true || checked == true
    val face = if (down && color == KeyColor.Cream) KeyColor.Latched else color
    val click = when {
        selected != null -> Modifier.selectable(
            selected = selected,
            enabled = enabled,
            role = Role.Tab,
            interactionSource = interaction,
            indication = ripple(),
            onClick = onClick,
        )
        checked != null -> Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = interaction,
            indication = ripple(),
            onValueChange = { onClick() },
        )
        else -> Modifier.clickable(
            enabled = enabled,
            role = Role.Button,
            interactionSource = interaction,
            indication = ripple(),
            onClick = onClick,
        )
    }
    Box(
        modifier = modifier
            .padding(bottom = travel)
            .then(click)
            .semantics {
                if (description != null) contentDescription = description
                if (state != null) stateDescription = state
            }
            .graphicsLayer {
                translationY = if (down || pressed) (travel.toPx() - 1.dp.toPx()) else 0f
                alpha = if (enabled) 1f else 0.55f
            }
            .drawBehind {
                val outline = KeyShape.createOutline(size, layoutDirection, this)
                if (!down && !pressed) {
                    translate(top = travel.toPx()) { drawOutline(outline, shadow) }
                }
                drawOutline(outline, face.face)
            }
            .drawWithContent {
                drawContent()
                val outline = KeyShape.createOutline(size, layoutDirection, this)
                val path = Path().apply { addRoundRect((outline as Outline.Rounded).roundRect) }
                clipPath(path) {
                    if (down || pressed) {
                        drawRect(Color.Black.copy(alpha = 0.3f), size = Size(size.width, 4.dp.toPx()))
                    } else {
                        drawRoundRect(
                            Color.White.copy(alpha = 0.5f),
                            topLeft = Offset.Zero,
                            size = Size(size.width, 2.dp.toPx()),
                            cornerRadius = CornerRadius.Zero,
                        )
                    }
                }
            }
            .heightIn(min = height),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = face.ink, modifier = Modifier.size(26.dp))
            KeyLabel(label, face.ink, labelSize)
        }
    }
}

/** Rótulo de una línea que encoge antes que cortarse (idiomas largos o letra grande). */
@Composable
internal fun KeyLabel(text: String, color: Color, size: TextUnit, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        modifier = modifier,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = size, stepSize = 0.5.sp),
        style = CaseteTypography.labelSmall.copy(
            color = color,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            lineHeight = TextUnit.Unspecified,
        ),
    )
}
