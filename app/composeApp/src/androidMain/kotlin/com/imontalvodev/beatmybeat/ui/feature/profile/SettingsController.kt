package com.imontalvodev.beatmybeat.ui.feature.profile

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.imontalvodev.beatmybeat.BuildConfig
import com.imontalvodev.beatmybeat.LocalSnackbarHostState
import com.imontalvodev.beatmybeat.R
import com.imontalvodev.beatmybeat.core.VersionCompare
import androidx.lifecycle.viewmodel.compose.viewModel
import com.imontalvodev.beatmybeat.ui.design.AppDesign
import com.imontalvodev.beatmybeat.ui.feature.analyze.LyricsBatchState
import com.imontalvodev.beatmybeat.ui.feature.analyze.rememberLyricsBatch
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerViewModel
import com.imontalvodev.beatmybeat.ui.network.GitHubReleaseInfo
import com.imontalvodev.beatmybeat.ui.network.ReleaseUpdateClient
import com.imontalvodev.beatmybeat.ui.theme.BeatMyBeatThemeProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
internal data class SettingsUiState(
    val versionName: String,
    val storageLocationLabel: String,
    val profiles: List<BeatMyBeatThemeProfile>,
    val activeProfileId: String,
    /** Pares (etiqueta de idioma, nombre propio). */
    val languageOptions: List<Pair<String, String>>,
    val currentLanguageName: String?,
    val languageDialogOpen: Boolean,
    val checkingUpdates: Boolean,
    /** Versión nueva encontrada: toca mostrar `ReleaseUpdateDialog`. */
    val pendingUpdate: GitHubReleaseInfo?,
    val design: AppDesign,
    /** El diseño usa su paleta propia porque el usuario no ha elegido ningún tema. */
    val usingDesignPalette: Boolean,
    /** Null hasta que se pide con [SettingsActions.loadLyricsStats]. */
    val lyricsBatch: LyricsBatchState?,
)

internal class SettingsActions(
    val pickStorageLocation: () -> Unit,
    val openStorageFolder: () -> Unit,
    val selectProfile: (String) -> Unit,
    val customizeBackground: () -> Unit,
    val customizeText: () -> Unit,
    val openAndroidAuto: () -> Unit,
    val showLanguageDialog: () -> Unit,
    val dismissLanguageDialog: () -> Unit,
    /** Cierra el diálogo y cambia el idioma si es distinto del actual. */
    val chooseLanguage: (languageTag: String) -> Unit,
    val checkForUpdates: () -> Unit,
    val dismissUpdate: () -> Unit,
    val openSourceCode: () -> Unit,
    val openPrivacyPolicy: () -> Unit,
    val openLicense: () -> Unit,
    val selectDesign: (AppDesign) -> Unit,
    /** Olvida el tema elegido y vuelve a la paleta del diseño. */
    val useDesignPalette: () -> Unit,
    /** Empieza a contar las letras que faltan; llamarlo solo si el diseño las ofrece en Ajustes. */
    val loadLyricsStats: () -> Unit,
    val startLyricsBatch: () -> Unit,
    val cancelLyricsBatch: () -> Unit,
)

internal class SettingsController(
    val state: SettingsUiState,
    val actions: SettingsActions,
)

/** Estado y lógica de Ajustes. No pinta nada; debe llamarse por encima del cambio de diseño. */
@Composable
internal fun rememberSettingsController(
    onChangeLanguage: (languageTag: String) -> Unit,
    onCustomizeBackground: () -> Unit,
    onCustomizeText: () -> Unit,
    onOpenAndroidAuto: () -> Unit,
    profiles: List<BeatMyBeatThemeProfile>,
    activeProfileId: String,
    onSelectProfile: (String) -> Unit,
    storageLocationLabel: String,
    onPickStorageLocation: () -> Unit,
    onOpenStorageFolder: () -> Unit,
    design: AppDesign,
    onSelectDesign: (AppDesign) -> Unit,
    userChoseTheme: Boolean,
    onUseDesignPalette: () -> Unit,
): SettingsController {
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    var pendingUpdate by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
    var checkingUpdates by remember { mutableStateOf(false) }

    var showLanguageDialog by remember { mutableStateOf(false) }
    val languageOptions = remember {
        listOf(
            "es" to "Español",
            "en" to "English",
            "pt" to "Português",
            "de" to "Deutsch",
            "hr" to "Hrvatski",
        )
    }

    val currentLanguageName = remember(languageOptions) {
        val tag = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
            .toLanguageTags()
            .substringBefore('-')
            .ifBlank { java.util.Locale.getDefault().language }
        languageOptions.firstOrNull { it.first == tag }?.second
    }

    var lyricsStatsRequested by remember { mutableStateOf(false) }
    val lyricsBatch = if (lyricsStatsRequested) {
        rememberLyricsBatch(active = true, playerViewModel = viewModel<PlayerViewModel>())
    } else {
        null
    }

    val state = SettingsUiState(
        versionName = BuildConfig.VERSION_NAME,
        storageLocationLabel = storageLocationLabel,
        profiles = profiles,
        activeProfileId = activeProfileId,
        languageOptions = languageOptions,
        currentLanguageName = currentLanguageName,
        languageDialogOpen = showLanguageDialog,
        checkingUpdates = checkingUpdates,
        pendingUpdate = pendingUpdate,
        design = design,
        usingDesignPalette = !userChoseTheme,
        lyricsBatch = lyricsBatch?.state,
    )

    val actions = SettingsActions(
        pickStorageLocation = onPickStorageLocation,
        openStorageFolder = onOpenStorageFolder,
        selectProfile = onSelectProfile,
        customizeBackground = onCustomizeBackground,
        customizeText = onCustomizeText,
        openAndroidAuto = onOpenAndroidAuto,
        showLanguageDialog = { showLanguageDialog = true },
        dismissLanguageDialog = { showLanguageDialog = false },
        chooseLanguage = { tag ->
            showLanguageDialog = false
            val selected = languageOptions.firstOrNull { it.first == tag }?.second == currentLanguageName
            if (!selected) onChangeLanguage(tag)
        },
        checkForUpdates = check@{
            if (checkingUpdates) return@check
            checkingUpdates = true
            scope.launch {
                val release = withContext(Dispatchers.IO) {
                    ReleaseUpdateClient.fetchLatestRelease()
                }
                checkingUpdates = false
                when {
                    release == null -> snackbarHostState.showSnackbar(
                        resources.getString(R.string.update_check_failed),
                    )
                    VersionCompare.isNewer(release.version, BuildConfig.VERSION_NAME) -> {
                        pendingUpdate = release
                    }
                    else -> snackbarHostState.showSnackbar(
                        resources.getString(R.string.update_up_to_date, BuildConfig.VERSION_NAME),
                    )
                }
            }
        },
        dismissUpdate = { pendingUpdate = null },
        openSourceCode = { context.openUrl("https://github.com/imontalvodev/BeatMyBeat") },
        openPrivacyPolicy = { context.openUrl("https://github.com/imontalvodev/BeatMyBeat/blob/main/PRIVACY.md") },
        openLicense = { context.openUrl("https://github.com/imontalvodev/BeatMyBeat/blob/main/LICENSE") },
        selectDesign = onSelectDesign,
        useDesignPalette = onUseDesignPalette,
        loadLyricsStats = { lyricsStatsRequested = true },
        startLyricsBatch = { lyricsBatch?.start?.invoke() },
        cancelLyricsBatch = { lyricsBatch?.cancel?.invoke() },
    )

    return SettingsController(state, actions)
}

private fun Context.openUrl(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
