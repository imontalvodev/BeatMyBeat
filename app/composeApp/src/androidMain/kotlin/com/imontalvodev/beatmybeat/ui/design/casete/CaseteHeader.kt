package com.imontalvodev.beatmybeat.ui.design.casete

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Cabecera amarilla de una pantalla; deja sitio a la barra de estado. */
@Composable
internal fun YellowHeader(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CaseteColors.Yellow)
            .statusBarsPadding()
            .padding(top = if (isShortScreen()) 0.dp else 6.dp),
    ) {
        content()
    }
}

/** Pestañas como las de un archivador: la elegida es del color de la balda. */
@Composable
internal fun <T> FolderTabs(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    onSelectedColor: Color = CaseteColors.Brown,
    idleColor: Color = CaseteColors.YellowDark,
) {
    val side = if (LocalConfiguration.current.screenWidthDp < 360) 12.dp else 18.dp
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .background(if (isSelected) onSelectedColor else idleColor)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(value) })
                    .heightIn(min = if (isSelected) 48.dp else 44.dp)
                    .padding(horizontal = side),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = CaseteTypography.titleMedium,
                    color = if (isSelected) Color.White else CaseteColors.Brown,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Línea bajo el título que abre un menú (orden de la lista). */
@Composable
internal fun SortLine(
    text: String,
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(role = Role.DropdownList) { open = true }
                .heightIn(min = 48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text,
                style = CaseteTypography.titleMedium,
                color = CaseteColors.Brown,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(CaseteIcons.Down, contentDescription = null, tint = CaseteColors.Brown, modifier = Modifier.size(18.dp))
        }
        CaseteMenu(open, { open = false }) {
            options.forEachIndexed { index, (label, selected) ->
                CaseteMenuItem(
                    text = label,
                    selected = selected,
                    onClick = {
                        open = false
                        onSelect(index)
                    },
                )
            }
        }
    }
}
