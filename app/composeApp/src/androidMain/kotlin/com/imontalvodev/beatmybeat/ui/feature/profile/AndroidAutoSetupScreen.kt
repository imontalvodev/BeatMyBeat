package com.imontalvodev.beatmybeat.ui.feature.profile

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.ui.theme.Radius
import com.imontalvodev.beatmybeat.ui.theme.ScreenHeader
import com.imontalvodev.beatmybeat.ui.theme.SectionLabel
import com.imontalvodev.beatmybeat.ui.theme.Spacing
import com.imontalvodev.beatmybeat.ui.theme.currentBeatMyBeatThemeProfile

private const val ANDROID_AUTO_PACKAGE = "com.google.android.projection.gearhead"

/** Un paso de la guía: título y cuerpo (ids de recurso). */
private data class SetupStep(val title: Int, val body: Int)

private val setupSteps = listOf(
    SetupStep(R.string.android_auto_setup_step1_title, R.string.android_auto_setup_step1_body),
    SetupStep(R.string.android_auto_setup_step2_title, R.string.android_auto_setup_step2_body),
    SetupStep(R.string.android_auto_setup_step3_title, R.string.android_auto_setup_step3_body),
    SetupStep(R.string.android_auto_setup_step4_title, R.string.android_auto_setup_step4_body),
    SetupStep(R.string.android_auto_setup_step5_title, R.string.android_auto_setup_step5_body),
    SetupStep(R.string.android_auto_setup_step6_title, R.string.android_auto_setup_step6_body),
)

private val featureItems = listOf(
    R.string.android_auto_setup_feature_browse,
    R.string.android_auto_setup_feature_search,
    R.string.android_auto_setup_feature_voice,
    R.string.android_auto_setup_feature_resume,
)

private val troubleItems = listOf(
    SetupStep(R.string.android_auto_setup_trouble_hidden_title, R.string.android_auto_setup_trouble_hidden_body),
    SetupStep(R.string.android_auto_setup_trouble_empty_title, R.string.android_auto_setup_trouble_empty_body),
    SetupStep(R.string.android_auto_setup_trouble_silent_title, R.string.android_auto_setup_trouble_silent_body),
    SetupStep(R.string.android_auto_setup_trouble_play_title, R.string.android_auto_setup_trouble_play_body),
)

/** Guía para activar BeatMyBeat en Android Auto cuando se instala fuera de Google Play. */
@Composable
fun AndroidAutoSetupScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val palette = currentBeatMyBeatThemeProfile()
    val bgBrush = Brush.verticalGradient(
        colors = listOf(palette.backgroundTop, palette.backgroundBottom),
    )
    val openFailedMessage = stringResource(R.string.android_auto_setup_open_failed)
    val autoInstalled = remember(context) { context.isAndroidAutoInstalled() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.lg),
    ) {
        ScreenHeader(
            title = stringResource(R.string.android_auto_setup_title),
            subtitle = stringResource(R.string.android_auto_setup_subtitle),
            leading = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.android_auto_setup_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
        )

        InfoCard(icon = Icons.Outlined.DirectionsCar) {
            Text(
                text = stringResource(R.string.android_auto_setup_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.height(Spacing.md))
        InfoCard(icon = Icons.Outlined.Shield) {
            Text(
                text = stringResource(R.string.android_auto_setup_safety),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionLabel(
            text = stringResource(R.string.android_auto_setup_steps_title),
            modifier = Modifier.semantics { heading() },
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            setupSteps.forEachIndexed { index, step ->
                StepCard(
                    number = index + 1,
                    title = stringResource(step.title),
                    body = stringResource(step.body),
                ) {
                    // El botón vive en el primer paso: Android Auto no tiene icono de lanzador.
                    if (index == 0) {
                        if (!autoInstalled) {
                            Text(
                                text = stringResource(R.string.android_auto_setup_not_installed),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = Spacing.xs),
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                if (!context.openAndroidAuto(autoInstalled)) {
                                    Toast.makeText(context, openFailedMessage, Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier.padding(top = Spacing.sm),
                        ) {
                            Text(stringResource(R.string.android_auto_setup_open_button))
                        }
                    }
                }
            }
        }

        SectionLabel(
            text = stringResource(R.string.android_auto_setup_features_title),
            modifier = Modifier.semantics { heading() },
        )
        SetupGroup {
            featureItems.forEachIndexed { index, text ->
                if (index > 0) SetupDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.size(Spacing.md))
                    Text(
                        text = stringResource(text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        SectionLabel(
            text = stringResource(R.string.android_auto_setup_trouble_title),
            modifier = Modifier.semantics { heading() },
        )
        SetupGroup {
            troubleItems.forEachIndexed { index, item ->
                if (index > 0) SetupDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = stringResource(item.title),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(item.body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xxl))
    }
}

/**
 * `true` si Android Auto está instalado. Requiere `<queries>` en el manifest (visibilidad de
 * paquetes, API 30+); ante cualquier fallo se asume que no está.
 */
private fun Context.isAndroidAutoInstalled(): Boolean = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(ANDROID_AUTO_PACKAGE, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(ANDROID_AUTO_PACKAGE, 0)
    }
}.isSuccess

/**
 * Abre la ficha de Android Auto en los ajustes del sistema (desde ahí se llega a «Ajustes
 * adicionales en la aplicación»). Si no está instalado, esa pantalla se abriría vacía sin lanzar
 * error, así que se va directo a Google Play. Devuelve false si nada abrió.
 */
private fun Context.openAndroidAuto(installed: Boolean): Boolean {
    val playStore = listOf(
        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$ANDROID_AUTO_PACKAGE")),
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$ANDROID_AUTO_PACKAGE")),
    )
    val attempts = if (installed) {
        listOf(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$ANDROID_AUTO_PACKAGE")),
        ) + playStore
    } else {
        playStore
    }
    return attempts.any { intent -> runCatching { startActivity(intent) }.isSuccess }
}

@Composable
private fun SetupGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.lg),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(content = content)
    }
}

@Composable
private fun SetupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = Spacing.lg),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
    )
}

/** Tarjeta con icono a la izquierda y texto a la derecha (introducción y aviso de seguridad). */
@Composable
private fun InfoCard(
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit,
) {
    SetupGroup {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.size(Spacing.md))
            Column(modifier = Modifier.weight(1f), content = content)
        }
    }
}

/** Tarjeta de un paso: insignia numerada, título, cuerpo y, opcionalmente, una acción. */
@Composable
private fun StepCard(
    number: Int,
    title: String,
    body: String,
    action: @Composable ColumnScope.() -> Unit = {},
) {
    val badgeDescription = stringResource(R.string.android_auto_setup_step_number, number)
    SetupGroup {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .clearAndSetSemantics { contentDescription = badgeDescription },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Spacer(modifier = Modifier.size(Spacing.md))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                action()
            }
        }
    }
}
