package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette — Warm Organic Rural Bengal ("সবুজ বাংলা")
val PaddyEmerald = Color(0xFF1B5E3C)
val OnPaddyEmerald = Color(0xFFFFFFFF)
val MistLeafContainer = Color(0xFFD5EDE0)
val OnMistLeafContainer = Color(0xFF072B19)

val TerracottaClay = Color(0xFFB55427)
val OnTerracottaClay = Color(0xFFFFFFFF)
val SoftTerracottaContainer = Color(0xFFFADFD2)
val OnSoftTerracottaContainer = Color(0xFF3A1504)

val HarvestOchre = Color(0xFF8F630F)
val OnHarvestOchre = Color(0xFFFFFFFF)
val GoldenStrawContainer = Color(0xFFFBEBC4)
val OnGoldenStrawContainer = Color(0xFF2D1D00)

val IvoryBackground = Color(0xFFFAF8F2)
val OnIvoryBackground = Color(0xFF1A1F1B)
val IvorySurface = Color(0xFFFAF8F2)
val IvorySurfaceLowest = Color(0xFFFFFFFF)
val IvorySurfaceLow = Color(0xFFF4F1EA)
val IvorySurfaceDefault = Color(0xFFEEEAE1)
val IvorySurfaceHigh = Color(0xFFE7E2D8)
val IvorySurfaceHighest = Color(0xFFDFDAD0)

val SageOutline = Color(0xFF6F7971)
val SageOutlineVariant = Color(0xFFC5CDC6)
val MutedForestText = Color(0xFF424B44)

val EmergencyCrimson = Color(0xFFC62828)
val OnEmergencyCrimson = Color(0xFFFFFFFF)
val EmergencyBlushContainer = Color(0xFFFDEAEA)
val OnEmergencyBlushContainer = Color(0xFF6B0E0E)

// Dark Palette — Deep Forest Night
val DarkEmerald = Color(0xFF84D3A9)
val OnDarkEmerald = Color(0xFF003920)
val DarkEmeraldContainer = Color(0xFF0F4C2E)
val OnDarkEmeraldContainer = Color(0xFFC3F0D6)

val DarkTerracotta = Color(0xFFF4B393)
val OnDarkTerracotta = Color(0xFF4E1D07)
val DarkTerracottaContainer = Color(0xFF7B3212)
val OnDarkTerracottaContainer = Color(0xFFFFDBC9)

val DarkOchre = Color(0xFFE8C46A)
val OnDarkOchre = Color(0xFF3F2B00)
val DarkOchreContainer = Color(0xFF5D4100)
val OnDarkOchreContainer = Color(0xFFFBE09B)

val NightForestBackground = Color(0xFF0F1511)
val OnNightForestBackground = Color(0xFFE1E6E1)
val NightForestLowest = Color(0xFF0A0F0C)
val NightForestLow = Color(0xFF151C18)
val NightForestDefault = Color(0xFF1B241E)
val NightForestHigh = Color(0xFF253029)
val NightForestHighest = Color(0xFF303C34)
val NightOutline = Color(0xFF88948A)
val NightOutlineVariant = Color(0xFF3F4A42)
val NightMutedText = Color(0xFFBAC5BC)

val DarkEmergencyRed = Color(0xFFFF8A80)
val OnDarkEmergencyRed = Color(0xFF5F0A0A)
val DarkEmergencyContainer = Color(0xFF6D1515)
val OnDarkEmergencyContainer = Color(0xFFFFDAD6)

@Immutable
data class AmarGramExtendedColors(
    val emergency: Color,
    val onEmergency: Color,
    val emergencyContainer: Color,
    val onEmergencyContainer: Color,
    val fireAccent: Color,
    val fireContainer: Color,
    val policeAccent: Color,
    val policeContainer: Color,
    val hospitalAccent: Color,
    val hospitalContainer: Color,
    val ambulanceAccent: Color,
    val ambulanceContainer: Color,
    val repAccent: Color,
    val repContainer: Color,
    val helplineAccent: Color,
    val helplineContainer: Color,
    val soldBadgeBg: Color,
    val soldBadgeText: Color,
    val heroScrimStart: Color,
    val heroScrimEnd: Color,
)

val LightAmarGramExtendedColors = AmarGramExtendedColors(
    emergency = EmergencyCrimson,
    onEmergency = OnEmergencyCrimson,
    emergencyContainer = EmergencyBlushContainer,
    onEmergencyContainer = OnEmergencyBlushContainer,
    fireAccent = Color(0xFFD84315),
    fireContainer = Color(0xFFFCE9E3),
    policeAccent = Color(0xFF1A4E8A),
    policeContainer = Color(0xFFE4EEF9),
    hospitalAccent = Color(0xFF0E6F64),
    hospitalContainer = Color(0xFFDEF2EE),
    ambulanceAccent = Color(0xFFC62828),
    ambulanceContainer = Color(0xFFFDEAEA),
    repAccent = Color(0xFF1B5E3C),
    repContainer = Color(0xFFDDF0E6),
    helplineAccent = Color(0xFF6B4C9A),
    helplineContainer = Color(0xFFEDE7F6),
    soldBadgeBg = Color(0xFF3E453F),
    soldBadgeText = Color(0xFFF7F5F0),
    heroScrimStart = Color(0x22000000),
    heroScrimEnd = Color(0xCC0D2418),
)

val DarkAmarGramExtendedColors = AmarGramExtendedColors(
    emergency = DarkEmergencyRed,
    onEmergency = OnDarkEmergencyRed,
    emergencyContainer = DarkEmergencyContainer,
    onEmergencyContainer = OnDarkEmergencyContainer,
    fireAccent = Color(0xFFFFAB91),
    fireContainer = Color(0xFF5D2111),
    policeAccent = Color(0xFF9AC5F8),
    policeContainer = Color(0xFF163252),
    hospitalAccent = Color(0xFF80CBC4),
    hospitalContainer = Color(0xFF103F39),
    ambulanceAccent = Color(0xFFFF8A80),
    ambulanceContainer = Color(0xFF5C1515),
    repAccent = Color(0xFF84D3A9),
    repContainer = Color(0xFF123D27),
    helplineAccent = Color(0xFFC8B0F0),
    helplineContainer = Color(0xFF35244F),
    soldBadgeBg = Color(0xFF5C635D),
    soldBadgeText = Color(0xFFFFFFFF),
    heroScrimStart = Color(0x33000000),
    heroScrimEnd = Color(0xE609160F),
)

val LocalAmarGramColors = staticCompositionLocalOf { LightAmarGramExtendedColors }
