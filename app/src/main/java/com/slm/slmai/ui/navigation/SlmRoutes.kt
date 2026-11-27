package com.slm.slmai.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface SlmRoute {
    @Serializable
    data object Splash : SlmRoute

    @Serializable
    data object OnboardingPermissions : SlmRoute

    @Serializable
    data object Home : SlmRoute

    @Serializable
    data object History : SlmRoute

    @Serializable
    data object Settings : SlmRoute

    @Serializable
    data object VoiceSelection : SlmRoute

    @Serializable
    data object Language : SlmRoute

    @Serializable
    data object Permissions : SlmRoute
}
