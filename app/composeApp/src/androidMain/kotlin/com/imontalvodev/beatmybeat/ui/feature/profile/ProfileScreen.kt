package com.imontalvodev.beatmybeat.ui.feature.profile

import com.imontalvodev.beatmybeat.ui.theme.BeatMyBeatThemeProfile
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.imontalvodev.beatmybeat.ui.design.AppDesign
import com.imontalvodev.beatmybeat.ui.design.LocalDesignScreens

@Composable
fun ProfileScreen(
    onChangeLanguage: (languageTag: String) -> Unit = {},
    onCustomizeBackground: () -> Unit = {},
    onCustomizeText: () -> Unit = {},
    onOpenAndroidAuto: () -> Unit = {},
    profiles: List<BeatMyBeatThemeProfile> = emptyList(),
    activeProfileId: String = "",
    onSelectProfile: (String) -> Unit = {},
    storageLocationLabel: String = "Music/BeatMyBeat/",
    onPickStorageLocation: () -> Unit = {},
    onOpenStorageFolder: () -> Unit = {},
    design: AppDesign = AppDesign.Portada,
    onSelectDesign: (AppDesign) -> Unit = {},
    userChoseTheme: Boolean = false,
    onUseDesignPalette: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val controller = rememberSettingsController(
        onChangeLanguage = onChangeLanguage,
        onCustomizeBackground = onCustomizeBackground,
        onCustomizeText = onCustomizeText,
        onOpenAndroidAuto = onOpenAndroidAuto,
        profiles = profiles,
        activeProfileId = activeProfileId,
        onSelectProfile = onSelectProfile,
        storageLocationLabel = storageLocationLabel,
        onPickStorageLocation = onPickStorageLocation,
        onOpenStorageFolder = onOpenStorageFolder,
        design = design,
        onSelectDesign = onSelectDesign,
        userChoseTheme = userChoseTheme,
        onUseDesignPalette = onUseDesignPalette,
    )
    LocalDesignScreens.current.Settings(controller.state, controller.actions, modifier)
}
