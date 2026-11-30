package com.imontalvodev.beatmybeat

import android.content.ComponentCallbacks2
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.saveable.rememberSaveable
import com.imontalvodev.beatmybeat.ui.feature.splash.SplashScreen
import com.imontalvodev.beatmybeat.ui.theme.Radius
import com.imontalvodev.beatmybeat.ui.theme.Spacing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.imontalvodev.beatmybeat.ui.theme.Motion
import com.imontalvodev.beatmybeat.ui.theme.DownloadStatusBar
import com.imontalvodev.beatmybeat.download.DownloadProgressBus
import com.imontalvodev.beatmybeat.service.SongDownloadService
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.imontalvodev.beatmybeat.playback.PlaybackServiceBinding
import com.imontalvodev.beatmybeat.ui.feature.analyze.AnalyzeScreen
import com.imontalvodev.beatmybeat.ui.feature.player.GlobalMiniPlayer
import com.imontalvodev.beatmybeat.ui.feature.player.PlayerScreen
import com.imontalvodev.beatmybeat.ui.feature.player.rememberHasActivePlayback
import com.imontalvodev.beatmybeat.ui.feature.profile.AndroidAutoSetupScreen
import com.imontalvodev.beatmybeat.ui.feature.profile.ProfileScreen
import com.imontalvodev.beatmybeat.ui.feature.update.ApkUpdateInstaller
import com.imontalvodev.beatmybeat.ui.feature.update.ReleaseUpdatePrompt
import com.imontalvodev.beatmybeat.ui.feature.update.UpdateDownloadStatusPrompt
import com.imontalvodev.beatmybeat.ui.feature.theme.ThemeCustomizerScreen
import com.imontalvodev.beatmybeat.ui.feature.theme.ThemeCustomizerSection
import com.imontalvodev.beatmybeat.ui.network.ArtworkCache
import com.imontalvodev.beatmybeat.ui.storage.StorageSettings
import com.imontalvodev.beatmybeat.ui.theme.BeatMyBeatTheme
import com.imontalvodev.beatmybeat.ui.theme.ThemeProfilesStore
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private fun applyLanguage(languageTag: String) {
        if (languageTag.isBlank()) return
        val locales = LocaleListCompat.forLanguageTags(languageTag)
        AppCompatDelegate.setApplicationLocales(locales)
    }

    @RequiresApi(Build.VERSION_CODES.KITKAT)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Solo afecta mientras la ventana está visible en primer plano: Android deja de
        // respetar el flag en cuanto la app pasa a segundo plano, sin necesidad de limpiarlo
        // manualmente en onPause.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        ApkUpdateInstaller.tryCompletePendingInstall(this)

        setContent {
            var localeCompositionEpoch by remember { mutableIntStateOf(0) }
            @Suppress("UNUSED_VARIABLE")
            val localeTick = localeCompositionEpoch

            val store = remember { ThemeProfilesStore(this) }
            val themeBootstrap = remember(store) {
                val loaded = store.loadProfiles()
                val active = store.coerceActiveProfileId(loaded.map { it.id }, loaded.first().id)
                loaded to active
            }
            var storageLabel by remember { mutableStateOf(StorageSettings.getLocationLabel(this)) }
            var profiles by remember { mutableStateOf(themeBootstrap.first) }
            var activeProfileId by remember { mutableStateOf(themeBootstrap.second) }
            val activeProfile = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()

            val storagePicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocumentTree(),
            ) { uri: Uri? ->
                if (uri != null) {
                    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    runCatching {
                        contentResolver.takePersistableUriPermission(uri, flags)
                    }
                    StorageSettings.setCustomTreeUri(this, uri)
                    storageLabel = StorageSettings.getLocationLabel(this)
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            BeatMyBeatTheme(themeProfile = activeProfile) {
                CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
                    ReleaseUpdatePrompt()
                    UpdateDownloadStatusPrompt()
                    // Splash de marca por encima de todo hasta pulsar «Entrar» (sobrevive a rotaciones).
                    var splashDone by rememberSaveable { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxSize()) {
                    PlaybackServiceBinding {
                        key(localeTick) {
                        val navController = rememberNavController()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStackEntry?.destination?.route
                    var playerImmersive by remember { mutableStateOf(false) }
                    val showBottomBar = currentRoute in TOP_LEVEL_ROUTES && !playerImmersive

                    fun navigateToTab(route: String) {
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            Column {
                                // Se conserva el último estado para que la barra no se vacíe
                                // durante la animación de salida al terminar la descarga.
                                val activeDownload by DownloadProgressBus.state.collectAsState()
                                var lastDownload by remember { mutableStateOf(activeDownload) }
                                if (activeDownload != null) lastDownload = activeDownload
                                AnimatedVisibility(
                                    // En Descargar ya hay una sección «En curso»: la barra global sería un duplicado.
                                    visible = activeDownload != null && !playerImmersive && currentRoute != "analyze",
                                    enter = expandVertically(tween(Motion.LAYOUT)) + fadeIn(tween(Motion.STANDARD)),
                                    exit = shrinkVertically(tween(Motion.LAYOUT)) + fadeOut(tween(Motion.QUICK)),
                                ) {
                                    lastDownload?.let { download ->
                                        DownloadStatusBar(
                                            download = download,
                                            onOpen = { navigateToTab("analyze") },
                                            onCancel = { SongDownloadService.cancelDownload(this@MainActivity) },
                                        )
                                    }
                                }
                                // Biblioteca pinta su propio mini reproductor (con carátula de la biblioteca);
                                // en el resto de pestañas se muestra este, leído del servicio.
                                val hasPlayback = rememberHasActivePlayback()
                                AnimatedVisibility(
                                    visible = hasPlayback && showBottomBar && currentRoute != "player",
                                    enter = expandVertically(tween(Motion.LAYOUT)) + fadeIn(tween(Motion.STANDARD)),
                                    exit = shrinkVertically(tween(Motion.LAYOUT)) + fadeOut(tween(Motion.QUICK)),
                                ) {
                                    GlobalMiniPlayer(onOpenPlayer = { navigateToTab("player") })
                                }
                                AnimatedVisibility(
                                    visible = showBottomBar,
                                    enter = expandVertically(tween(Motion.LAYOUT)) + fadeIn(tween(Motion.STANDARD)),
                                    exit = shrinkVertically(tween(Motion.LAYOUT)) + fadeOut(tween(Motion.QUICK)),
                                ) {
                                    AppNavigationBar(
                                        currentRoute = currentRoute,
                                        onSelect = ::navigateToTab,
                                    )
                                }
                            }
                        },
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = "player",
                            modifier = Modifier.padding(innerPadding),
                            // Entre pestañas: fundido (Material "fade through"). Deslizar lateralmente
                            // sugiere jerarquía, y las pestañas son hermanas.
                            enterTransition = {
                                if (isTabSwitch()) fadeIn(tween(Motion.STANDARD))
                                else fadeIn(tween(Motion.STANDARD)) + slideInHorizontally(tween(Motion.LAYOUT)) { it / 10 }
                            },
                            exitTransition = {
                                if (isTabSwitch()) fadeOut(tween(Motion.QUICK))
                                else fadeOut(tween(Motion.QUICK)) + slideOutHorizontally(tween(Motion.LAYOUT)) { -it / 10 }
                            },
                            popEnterTransition = {
                                if (isTabSwitch()) fadeIn(tween(Motion.STANDARD))
                                else fadeIn(tween(Motion.STANDARD)) + slideInHorizontally(tween(Motion.LAYOUT)) { -it / 10 }
                            },
                            popExitTransition = {
                                if (isTabSwitch()) fadeOut(tween(Motion.QUICK))
                                else fadeOut(tween(Motion.QUICK)) + slideOutHorizontally(tween(Motion.LAYOUT)) { it / 10 }
                            },
                        ) {
                            composable("analyze") {
                                AnalyzeScreen()
                            }
                            composable("player") {
                                PlayerScreen(
                                    onNavigateToDownloader = { navigateToTab("analyze") },
                                    onImmersiveChange = { playerImmersive = it },
                                )
                            }
                            composable("profile") {
                                ProfileScreen(
                                    profiles = profiles,
                                    activeProfileId = activeProfileId,
                                    onSelectProfile = { id ->
                                        activeProfileId = id
                                        store.saveActiveProfileId(id)
                                    },
                                    onChangeLanguage = { languageTag ->
                                        applyLanguage(languageTag)
                                        localeCompositionEpoch++
                                    },
                                    storageLocationLabel = storageLabel,
                                    onPickStorageLocation = { storagePicker.launch(null) },
                                    onOpenStorageFolder = {
                                        val customTree = StorageSettings.getCustomTreeUri(this@MainActivity)
                                        val targetTreeUri = customTree
                                            ?: Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AMusic%2FBeatMyBeat")
                                        val targetDocUri = runCatching {
                                            val treeId = DocumentsContract.getTreeDocumentId(targetTreeUri)
                                            DocumentsContract.buildDocumentUriUsingTree(targetTreeUri, treeId)
                                        }.getOrDefault(targetTreeUri)

                                        val opened = runCatching {
                                            startActivity(
                                                Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(targetDocUri, DocumentsContract.Document.MIME_TYPE_DIR)
                                                    addFlags(
                                                        Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                                                            Intent.FLAG_GRANT_PREFIX_URI_PERMISSION,
                                                    )
                                                },
                                            )
                                            true
                                        }.recoverCatching {
                                            startActivity(
                                                Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                                                    putExtra(DocumentsContract.EXTRA_INITIAL_URI, targetTreeUri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                },
                                            )
                                            true
                                        }.getOrDefault(false)
                                        if (!opened) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    message = this@MainActivity.getString(R.string.profile_folder_open_failed),
                                                    duration = SnackbarDuration.Short,
                                                )
                                            }
                                        }
                                    },
                                    onCustomizeBackground = { navController.navigate("theme-customizer/background") },
                                    onCustomizeText = { navController.navigate("theme-customizer/text") },
                                    onOpenAndroidAuto = { navController.navigate("android-auto-setup") },
                                )
                            }
                            composable("android-auto-setup") {
                                AndroidAutoSetupScreen(onBack = { navController.popBackStack() })
                            }
                            composable("theme-customizer/background") {
                                ThemeCustomizerScreen(
                                    section = ThemeCustomizerSection.Background,
                                    onBack = { navController.popBackStack() },
                                    profiles = profiles,
                                    activeProfileId = activeProfileId,
                                    onApplyProfile = { id ->
                                        activeProfileId = id
                                        store.saveActiveProfileId(id)
                                    },
                                    onDeleteProfile = { id ->
                                        profiles = profiles.filterNot { it.id == id }.ifEmpty { store.defaultProfiles() }
                                        if (activeProfileId == id) {
                                            activeProfileId = profiles.first().id
                                            store.saveActiveProfileId(activeProfileId)
                                        }
                                        store.saveProfiles(profiles)
                                    },
                                    onSaveProfile = { profile ->
                                        profiles = if (profiles.any { it.id == profile.id }) {
                                            profiles.map { existing -> if (existing.id == profile.id) profile else existing }
                                        } else {
                                            profiles + profile
                                        }
                                        store.saveProfiles(profiles)
                                        activeProfileId = profile.id
                                        store.saveActiveProfileId(profile.id)
                                    },
                                )
                            }
                            composable("theme-customizer/text") {
                                ThemeCustomizerScreen(
                                    section = ThemeCustomizerSection.Text,
                                    onBack = { navController.popBackStack() },
                                    profiles = profiles,
                                    activeProfileId = activeProfileId,
                                    onApplyProfile = { id ->
                                        activeProfileId = id
                                        store.saveActiveProfileId(id)
                                    },
                                    onDeleteProfile = { id ->
                                        profiles = profiles.filterNot { it.id == id }.ifEmpty { store.defaultProfiles() }
                                        if (activeProfileId == id) {
                                            activeProfileId = profiles.first().id
                                            store.saveActiveProfileId(activeProfileId)
                                        }
                                        store.saveProfiles(profiles)
                                    },
                                    onSaveProfile = { profile ->
                                        profiles = if (profiles.any { it.id == profile.id }) {
                                            profiles.map { existing -> if (existing.id == profile.id) profile else existing }
                                        } else {
                                            profiles + profile
                                        }
                                        store.saveProfiles(profiles)
                                        activeProfileId = profile.id
                                        store.saveActiveProfileId(profile.id)
                                    },
                                )
                            }
                        }
                    }
                        } // localeTick
                    } // PlaybackServiceBinding
                    // Franja de la barra de estado con el tope del degradado de las pantallas
                    // (el Scaffold pinta ahí el color del extremo opuesto y se vería un corte).
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .windowInsetsTopHeight(WindowInsets.statusBars)
                            .background(activeProfile.backgroundTop),
                    )
                    AnimatedVisibility(
                        visible = !splashDone,
                        enter = fadeIn(tween(Motion.STANDARD)),
                        exit = fadeOut(tween(Motion.BRAND)),
                    ) {
                        SplashScreen(onEnter = { splashDone = true })
                    }
                    } // Box splash
                } // CompositionLocalProvider
            } // BeatMyBeatTheme
        } // setContent
    } // onCreate

    override fun onResume() {
        super.onResume()
        ApkUpdateInstaller.tryCompletePendingInstall(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // UI oculta: las carátulas se recargan al volver; mejor soltarlas que morir por LMK.
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) ArtworkCache.clear()
    }
}

private val TOP_LEVEL_ROUTES = setOf("player", "analyze", "profile")

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.route in TOP_LEVEL_ROUTES && targetState.destination.route in TOP_LEVEL_ROUTES

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
)

// Orden del lienzo «Charca»: Analizar · Biblioteca · Perfil. Se arranca en Biblioteca.
private val NAV_TABS = listOf(
    NavTab("analyze", R.string.nav_download, Icons.Filled.Download, Icons.Outlined.Download),
    NavTab("player", R.string.nav_player, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
    NavTab("profile", R.string.nav_profile, Icons.Filled.Settings, Icons.Outlined.Settings),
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
