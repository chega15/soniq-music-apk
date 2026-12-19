package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.CustomAccent

// Obsidian Studio Dark Foundation
val ObsidianBg = Color(0xFF0A0C12)
val ObsidianSurface = Color(0xFF121621)
val ObsidianSurfaceHigh = Color(0xFF1B2131)
val ObsidianOutline = Color(0xFF283045)
val IvoryText = Color(0xFFF5F3EE)
val MutedSlateText = Color(0xFFA2A8B8)

// Alabaster Light Foundation
val AlabasterBg = Color(0xFFF8F6F1)
val AlabasterSurface = Color(0xFFFFFFFF)
val AlabasterSurfaceHigh = Color(0xFFEEECE5)
val AlabasterOutline = Color(0xFFDAD5CA)
val InkText = Color(0xFF12151C)
val WarmGrayText = Color(0xFF5E626E)

// Luxury Brand Accents
val AmberGold = Color(0xFFF5A623)
val AmberGoldDark = Color(0xFFB36D00)
val AmberGoldContainerDark = Color(0xFF3E2908)
val AmberGoldContainerLight = Color(0xFFFFEBC8)

val EmeraldPulse = Color(0xFF10B981)
val EmeraldDark = Color(0xFF047857)
val EmeraldContainerDark = Color(0xFF0A3226)
val EmeraldContainerLight = Color(0xFFD1FAE5)

val ElectricCyan = Color(0xFF22D3EE)
val CyanDark = Color(0xFF0E7490)
val CyanContainerDark = Color(0xFF0B313C)
val CyanContainerLight = Color(0xFFCFFAFE)

val RoseVelvet = Color(0xFFF43F5E)
val RoseDark = Color(0xFFBE123C)
val RoseContainerDark = Color(0xFF3E101C)
val RoseContainerLight = Color(0xFFFFE4E6)

val VioletNebula = Color(0xFFA78BFA)
val VioletDark = Color(0xFF6D28D9)
val VioletContainerDark = Color(0xFF291A4F)
val VioletContainerLight = Color(0xFFEDE9FE)

data class AccentPalette(
    val primaryDark: Color,
    val primaryLight: Color,
    val containerDark: Color,
    val containerLight: Color,
    val onPrimaryDark: Color,
    val onPrimaryLight: Color
)

fun accentPaletteFor(accent: CustomAccent): AccentPalette = when (accent) {
    CustomAccent.AMBER -> AccentPalette(
        primaryDark = AmberGold,
        primaryLight = AmberGoldDark,
        containerDark = AmberGoldContainerDark,
        containerLight = AmberGoldContainerLight,
        onPrimaryDark = Color(0xFF1B1200),
        onPrimaryLight = Color.White
    )
    CustomAccent.EMERALD -> AccentPalette(
        primaryDark = EmeraldPulse,
        primaryLight = EmeraldDark,
        containerDark = EmeraldContainerDark,
        containerLight = EmeraldContainerLight,
        onPrimaryDark = Color(0xFF022117),
        onPrimaryLight = Color.White
    )
    CustomAccent.CYAN -> AccentPalette(
        primaryDark = ElectricCyan,
        primaryLight = CyanDark,
        containerDark = CyanContainerDark,
        containerLight = CyanContainerLight,
        onPrimaryDark = Color(0xFF022026),
        onPrimaryLight = Color.White
    )
    CustomAccent.ROSE -> AccentPalette(
        primaryDark = RoseVelvet,
        primaryLight = RoseDark,
        containerDark = RoseContainerDark,
        containerLight = RoseContainerLight,
        onPrimaryDark = Color(0xFF290209),
        onPrimaryLight = Color.White
    )
    CustomAccent.VIOLET -> AccentPalette(
        primaryDark = VioletNebula,
        primaryLight = VioletDark,
        containerDark = VioletContainerDark,
        containerLight = VioletContainerLight,
        onPrimaryDark = Color(0xFF1A093A),
        onPrimaryLight = Color.White
    )
}
