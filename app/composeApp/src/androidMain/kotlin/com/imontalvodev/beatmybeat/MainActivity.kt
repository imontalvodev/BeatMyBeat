package com.imontalvodev.beatmybeat

import android.content.ComponentCallbacks2
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import com.imontalvodev.beatmybeat.ui.design.AppDesignStore
import com.imontalvodev.beatmybeat.ui.design.AppRoutes
import com.imontalvodev.beatmybeat.ui.design.BarActions
import com.imontalvodev.beatmybeat.ui.design.BarUiState
import com.imontalvodev.beatmybeat.ui.design.DesignThemeInput
import com.imontalvodev.beatmybeat.ui.design.LocalDesignScreens
import com.imontalvodev.beatmybeat.ui.design.SystemBarStyle
import com.imontalvodev.beatmybeat.ui.design.screensFor
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.graphics.Color
import android.os.Bundle
import android.provider.DocumentsContract
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle as EdgeToEdgeStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.Alignment
import androidx.compose.runtime.saveable.rememberSaveable
import com.imontalvodev.beatmybeat.ui.feature.splash.SplashScreen
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.imontalvodev.beatmybeat.ui.theme.Motion
import com.imontalvodev.beatmybeat.download.DownloadProgressBus
import com.imontalvodev.beatmybeat.service.SongDownloadService
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
            var userChoseTheme by remember { mutableStateOf(store.loadUserChoseTheme()) }
            fun setUserChoseTheme(chosen: Boolean) {
                userChoseTheme = chosen
                store.saveUserChoseTheme(chosen)
            }

            val designStore = remember { AppDesignStore(this) }
            var design by remember { mutableStateOf(designStore.load()) }
            val screens = screensFor(design)
            val designTheme = screens.theme(DesignThemeInput(activeProfile, userChoseTheme))
            // Lo que el marco de la app (franja de estado, barras del sistema) sabe de la pantalla actual.
            var chromeRoute by remember { mutableStateOf<String?>(null) }
            var chromeImmersive by remember { mutableStateOf(false) }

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

            // Un único punto de llamada para todos los diseños: cambiar de diseño no desmonta la app.
            BeatMyBeatTheme(
                themeProfile = designTheme.profile,
                typography = designTheme.typography,
                applySystemBars = false,
            ) {
                CompositionLocalProvider(
                    LocalSnackbarHostState provides snackbarHostState,
                    LocalDesignScreens provides screens,
                ) {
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
                    val showBottomBar = currentRoute in AppRoutes.TOP_LEVEL && !playerImmersive
                    SideEffect {
                        chromeRoute = currentRoute
                        chromeImmersive = playerImmersive
                    }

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
                            // Se conserva el último estado para que la barra no se vacíe
                            // durante la animación de salida al terminar la descarga.
                            val activeDownload by DownloadProgressBus.state.collectAsState()
                            val queuedDownloads by DownloadProgressBus.queued.collectAsState()
                            var lastDownload by remember { mutableStateOf(activeDownload) }
                            if (activeDownload != null) lastDownload = activeDownload
                            screens.BottomBar(
                                state = BarUiState(
                                    currentRoute = currentRoute,
                                    showNavigation = showBottomBar,
                                    playerImmersive = playerImmersive,
                                    activeDownload = activeDownload,
                                    lastDownload = lastDownload,
                                    queuedDownloads = queuedDownloads,
                                    hasPlayback = rememberHasActivePlayback(),
                                ),
                                actions = BarActions(
                                    navigate = ::navigateToTab,
                                    cancelDownload = { SongDownloadService.cancelDownload(this@MainActivity) },
                                ),
                            )
                        },
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = "player",
                            modifier = Modifier.padding(
                                if (screens.drawsBehindStatusBar(currentRoute, playerImmersive)) {
                                    PaddingValues(
                                        start = innerPadding.calculateStartPadding(LocalLayoutDirection.current),
                                        end = innerPadding.calculateEndPadding(LocalLayoutDirection.current),
                                        bottom = innerPadding.calculateBottomPadding(),
                                    )
                                } else {
                                    innerPadding
                                },
                            ),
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
                                        setUserChoseTheme(true)
                                    },
                                    design = design,
                                    onSelectDesign = {
                                        design = it
                                        designStore.save(it)
                                    },
                                    userChoseTheme = userChoseTheme,
                                    onUseDesignPalette = { setUserChoseTheme(false) },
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
                                        setUserChoseTheme(true)
                                    },
                                    onDeleteProfile = { id ->
                                        profiles = profiles.filterNot { it.id == id }.ifEmpty { store.defaultProfiles() }
                                        if (activeProfileId == id) {
                                            activeProfileId = profiles.first().id
                                            store.saveActiveProfileId(activeProfileId)
                                            setUserChoseTheme(false)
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
                                        setUserChoseTheme(true)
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
                                        setUserChoseTheme(true)
                                    },
                                    onDeleteProfile = { id ->
                                        profiles = profiles.filterNot { it.id == id }.ifEmpty { store.defaultProfiles() }
                                        if (activeProfileId == id) {
                                            activeProfileId = profiles.first().id
                                            store.saveActiveProfileId(activeProfileId)
                                            setUserChoseTheme(false)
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
                                        setUserChoseTheme(true)
                                    },
                                )
                            }
                        }
                    }
                        } // localeTick
                    } // PlaybackServiceBinding
                    screens.StatusBarBackground(
                        route = chromeRoute,
                        playerImmersive = chromeImmersive,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .windowInsetsTopHeight(WindowInsets.statusBars),
                    )
                    SystemBarsEffect(screens.systemBars(designTheme, chromeRoute, chromeImmersive))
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

/**
 * Iconos de las barras del sistema según el diseño y la pantalla. Se pasa el estilo a
 * `enableEdgeToEdge` porque este se reaplica solo al cambiar la configuración: retocar únicamente
 * los iconos dejaba después los del modo del sistema (negros sobre un fondo oscuro).
 */
@Composable
private fun SystemBarsEffect(style: SystemBarStyle) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    LaunchedEffect(activity, style) {
        activity.enableEdgeToEdge(
            statusBarStyle = edgeToEdgeStyle(style.darkStatusIcons),
            navigationBarStyle = edgeToEdgeStyle(style.darkNavigationIcons),
        )
    }
}

private fun edgeToEdgeStyle(darkIcons: Boolean): EdgeToEdgeStyle =
    if (darkIcons) {
        // El segundo color solo se usa donde Android no sabe pintar iconos oscuros.
        EdgeToEdgeStyle.light(Color.TRANSPARENT, Color.argb(0x80, 0x1b, 0x1b, 0x1b))
    } else {
        EdgeToEdgeStyle.dark(Color.TRANSPARENT)
    }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.route in AppRoutes.TOP_LEVEL && targetState.destination.route in AppRoutes.TOP_LEVEL
