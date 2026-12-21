package com.ivy.wallet.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ivy.wallet.R

object MonefyColors {
    val PrimaryGreen = Color(0xFF7BC896)
    val DarkGreen = Color(0xFF174B35)
    val IncomeGreen = Color(0xFF39A86B)
    val Background = Color(0xFFF7F9F6)
    val SurfaceCard = Color(0xFFFFFFFF)
    val SoftGreenTint = Color(0xFFE7F4EB)
    val Yellow = Color(0xFFF2C94C)
    val TextPrimary = Color(0xFF202820)
    val TextSecondary = Color(0xFF5E6D61)
    val ExpenseRed = Color(0xFFE36B6B)
    val TransferBlue = Color(0xFF4A90D9)
    val EmptyRing = Color(0xFFC6D1C8)
    val OutlineSoft = Color(0xFFDCE5DD)
    val DarkBg = Color(0xFF0F1712)
    val DarkSurface = Color(0xFF17231C)
    val DarkSurfaceVariant = Color(0xFF203127)
    val TrueBlack = Color(0xFF000000)

    val CategoryPalette: List<Color> = listOf(
        Color(0xFF7BC896), // Sage Green
        Color(0xFFE36B6B), // Coral Red
        Color(0xFFF2C94C), // Warm Yellow
        Color(0xFF5B9BD5), // Sky Blue
        Color(0xFFEC7FA9), // Soft Pink
        Color(0xFF9B7EDE), // Lavender Purple
        Color(0xFFF2994A), // Tangerine
        Color(0xFF4ABDAC), // Teal
        Color(0xFF6C7A89), // Slate
        Color(0xFF81B622), // Olive Lime
        Color(0xFFE07A5F), // Terracotta
        Color(0xFF3D5A80), // Deep Steel
    )
}

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold),
)

val MonefyTypography = Typography(
    displayLarge = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 42.sp),
    headlineLarge = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = CairoFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)

private val MonefyLightColorScheme = lightColorScheme(
    primary = MonefyColors.PrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = MonefyColors.SoftGreenTint,
    onPrimaryContainer = MonefyColors.DarkGreen,
    secondary = MonefyColors.DarkGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5EADF),
    onSecondaryContainer = MonefyColors.DarkGreen,
    tertiary = MonefyColors.Yellow,
    onTertiary = MonefyColors.TextPrimary,
    background = MonefyColors.Background,
    onBackground = MonefyColors.TextPrimary,
    surface = MonefyColors.SurfaceCard,
    onSurface = MonefyColors.TextPrimary,
    surfaceVariant = Color(0xFFECF2EC),
    onSurfaceVariant = MonefyColors.TextSecondary,
    error = MonefyColors.ExpenseRed,
    onError = Color.White,
    outline = MonefyColors.OutlineSoft,
    outlineVariant = Color(0xFFE3EBE4),
)

private val MonefyDarkColorScheme = darkColorScheme(
    primary = MonefyColors.PrimaryGreen,
    onPrimary = MonefyColors.DarkGreen,
    primaryContainer = MonefyColors.DarkGreen,
    onPrimaryContainer = MonefyColors.SoftGreenTint,
    secondary = MonefyColors.Yellow,
    onSecondary = MonefyColors.TextPrimary,
    secondaryContainer = Color(0xFF234A37),
    onSecondaryContainer = MonefyColors.SoftGreenTint,
    tertiary = MonefyColors.Yellow,
    onTertiary = MonefyColors.TextPrimary,
    background = MonefyColors.DarkBg,
    onBackground = Color(0xFFEAF2EC),
    surface = MonefyColors.DarkSurface,
    onSurface = Color(0xFFEAF2EC),
    surfaceVariant = MonefyColors.DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFA7B8AB),
    error = Color(0xFFEF8282),
    onError = Color(0xFF3E1010),
    outline = Color(0xFF2E4337),
    outlineVariant = Color(0xFF23352B),
)

@Composable
fun MonefyTheme(
    dark: Boolean = isSystemInDarkTheme(),
    isTrueBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scheme = when {
        dark && isTrueBlack -> MonefyDarkColorScheme.copy(
            background = MonefyColors.TrueBlack,
            surface = Color(0xFF0A0F0C),
        )
        dark -> MonefyDarkColorScheme
        else -> MonefyLightColorScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = MonefyTypography,
        content = content,
    )
}
