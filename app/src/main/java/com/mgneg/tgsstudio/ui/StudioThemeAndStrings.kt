package com.mgneg.tgsstudio.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.LayoutDirection

enum class AppLanguage(val code: String, val nativeName: String) {
    AR("ar", "العربية"),
    EN("en", "English");

    val isArabic: Boolean get() = this == AR
    val layoutDirection: LayoutDirection
        get() = if (this == AR) LayoutDirection.Rtl else LayoutDirection.Ltr
}

enum class AppThemeMode {
    DARK,
    LIGHT;

    val isDark: Boolean get() = this == DARK
}

@Immutable
data class StudioPalette(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val cardElevated: Color,
    val acidLime: Color,
    val acidLimeInk: Color,
    val royalPurple: Color,
    val royalPurpleSoft: Color,
    val mintAccent: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val stageBg: Color,
    val pillNavBg: Color,
    val glassBorder: Color,
    val successGreen: Color
)

val DarkStudioPalette = StudioPalette(
    isDark = true,
    background = Color(0xFF14141C),
    card = Color(0xFF1F1F2B),
    cardElevated = Color(0xFF282838),
    acidLime = Color(0xFFBAFA2E),
    acidLimeInk = Color(0xFF121218),
    royalPurple = Color(0xFF6C47FF),
    royalPurpleSoft = Color(0xFF7F5EFF),
    mintAccent = Color(0xFF66F0E3),
    textPrimary = Color(0xFFFFFFFF),
    textMuted = Color(0xFF9E9EB5),
    stageBg = Color(0xFF0E0E15),
    pillNavBg = Color(0xDD222232),
    glassBorder = Color(0x28FFFFFF),
    successGreen = Color(0xFF00E676)
)

val LightStudioPalette = StudioPalette(
    isDark = false,
    background = Color(0xFFF3F4FA),
    card = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFE7E9F5),
    acidLime = Color(0xFFB3F522),
    acidLimeInk = Color(0xFF12131A),
    royalPurple = Color(0xFF5B37F5),
    royalPurpleSoft = Color(0xFF7150FF),
    mintAccent = Color(0xFF008F80),
    textPrimary = Color(0xFF151624),
    textMuted = Color(0xFF5E6078),
    stageBg = Color(0xFF171824),
    pillNavBg = Color(0xEEFFFFFF),
    glassBorder = Color(0x22151624),
    successGreen = Color(0xFF00A854)
)

fun studioMaterialColorScheme(mode: AppThemeMode): ColorScheme = when (mode) {
    AppThemeMode.DARK -> darkColorScheme(
        primary = DarkStudioPalette.acidLime,
        onPrimary = DarkStudioPalette.acidLimeInk,
        secondary = DarkStudioPalette.royalPurple,
        onSecondary = Color.White,
        tertiary = DarkStudioPalette.mintAccent,
        background = DarkStudioPalette.background,
        surface = DarkStudioPalette.card,
        surfaceVariant = DarkStudioPalette.cardElevated,
        onBackground = DarkStudioPalette.textPrimary,
        onSurface = DarkStudioPalette.textPrimary,
        onSurfaceVariant = DarkStudioPalette.textMuted
    )
    AppThemeMode.LIGHT -> lightColorScheme(
        primary = LightStudioPalette.royalPurple,
        onPrimary = Color.White,
        secondary = LightStudioPalette.acidLime,
        onSecondary = LightStudioPalette.acidLimeInk,
        tertiary = LightStudioPalette.mintAccent,
        background = LightStudioPalette.background,
        surface = LightStudioPalette.card,
        surfaceVariant = LightStudioPalette.cardElevated,
        onBackground = LightStudioPalette.textPrimary,
        onSurface = LightStudioPalette.textPrimary,
        onSurfaceVariant = LightStudioPalette.textMuted
    )
}

val LocalStudioPalette = staticCompositionLocalOf { DarkStudioPalette }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.AR }

@Composable
fun tr(ar: String, en: String): String =
    if (LocalAppLanguage.current == AppLanguage.AR) ar else en
