package com.clearmycraft.clearmyandroid.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.clearmycraft.clearmyandroid.core.model.AppSection
import com.clearmycraft.clearmyandroid.core.model.VaultSubTab

val ObsidianCanvas = Color(0xFF090A14)
val ObsidianElevated = Color(0xFF101223)
val GlassWhite08 = Color.White.copy(alpha = 0.08f)
val TextPrimary = Color(0xFFF6F7FB)
val TextSecondary = Color(0xFFA9B0C6)
val TextMuted = Color(0xFF737B96)

data class AuroraPalette(
    val primary: Color,
    val secondary: Color,
    val glow: Color
)

fun auroraPaletteFor(
    section: AppSection,
    vaultSubTab: VaultSubTab = VaultSubTab.APPS
): AuroraPalette = when (section) {
    AppSection.SMART_CARE -> AuroraPalette(
        primary = Color(0xFF7C5CFF),
        secondary = Color(0xFFC084FC),
        glow = Color(0xFF4F46E5)
    )
    AppSection.SHIELD -> AuroraPalette(
        primary = Color(0xFFF43F5E),
        secondary = Color(0xFFFB923C),
        glow = Color(0xFFBE123C)
    )
    AppSection.DECLUTTER -> AuroraPalette(
        primary = Color(0xFFE879F9),
        secondary = Color(0xFFFB7185),
        glow = Color(0xFFBE185D)
    )
    AppSection.SPACE_LENS -> AuroraPalette(
        primary = Color(0xFF38BDF8),
        secondary = Color(0xFF2DD4BF),
        glow = Color(0xFF0284C7)
    )
    AppSection.VAULT -> when (vaultSubTab) {
        VaultSubTab.APPS -> AuroraPalette(
            primary = Color(0xFFFBBF24),
            secondary = Color(0xFFFB7185),
            glow = Color(0xFFD97706)
        )
        VaultSubTab.TRASH, VaultSubTab.HISTORY -> AuroraPalette(
            primary = Color(0xFF34D399),
            secondary = Color(0xFF2DD4BF),
            glow = Color(0xFF059669)
        )
    }
}

private val ClearMyTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 46.sp,
        letterSpacing = (-1.2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun ClearMyAndroidTheme(
    section: AppSection = AppSection.SMART_CARE,
    vaultSubTab: VaultSubTab = VaultSubTab.APPS,
    content: @Composable () -> Unit
) {
    val palette = auroraPaletteFor(section, vaultSubTab)
    val scheme = darkColorScheme(
        primary = palette.primary,
        secondary = palette.secondary,
        background = ObsidianCanvas,
        surface = ObsidianElevated,
        onPrimary = Color.White,
        onSecondary = Color.White,
        onBackground = TextPrimary,
        onSurface = TextPrimary,
        onSurfaceVariant = TextSecondary
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = ClearMyTypography,
        content = content
    )
}
