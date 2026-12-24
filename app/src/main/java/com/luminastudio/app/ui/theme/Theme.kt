package com.luminastudio.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val LuminaDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFC174),
    onPrimary = Color(0xFF472A00),
    primaryContainer = Color(0xFFF59E0B),
    onPrimaryContainer = Color(0xFF613B00),
    secondary = Color(0xFFF0BD82),
    onSecondary = Color(0xFF472A00),
    secondaryContainer = Color(0xFF62400F),
    onSecondaryContainer = Color(0xFFDDAC72),
    tertiary = Color(0xFF56E5A9),
    onTertiary = Color(0xFF003824),
    tertiaryContainer = Color(0xFF30C88F),
    onTertiaryContainer = Color(0xFF004E34),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF151311),
    onBackground = Color(0xFFE8E1DD),
    surface = Color(0xFF151311),
    onSurface = Color(0xFFE8E1DD),
    surfaceVariant = Color(0xFF534434),
    onSurfaceVariant = Color(0xFFD8C3AD),
    surfaceContainerLowest = Color(0xFF100E0C),
    surfaceContainerLow = Color(0xFF1D1B19),
    surfaceContainer = Color(0xFF211F1D),
    surfaceContainerHigh = Color(0xFF2C2927),
    surfaceContainerHighest = Color(0xFF373432),
    outline = Color(0xFFA08E7A),
    outlineVariant = Color(0xFF534434),
    inverseSurface = Color(0xFFE8E1DD),
    inverseOnSurface = Color(0xFF33302D),
    inversePrimary = Color(0xFF855300),
)

private val LuminaLightColorScheme = lightColorScheme(
    primary = Color(0xFF855300),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF59E0B),
    onPrimaryContainer = Color(0xFF613B00),
    secondary = Color(0xFF7D5725),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFCB8F),
    onSecondaryContainer = Color(0xFF795423),
    tertiary = Color(0xFF006C49),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF30C88F),
    onTertiaryContainer = Color(0xFF004E34),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFFFF8F4),
    onBackground = Color(0xFF1D1B19),
    surface = Color(0xFFFFF8F4),
    onSurface = Color(0xFF1D1B19),
    surfaceVariant = Color(0xFFF5DFC8),
    onSurfaceVariant = Color(0xFF534434),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9F2EE),
    surfaceContainer = Color(0xFFF3EDE9),
    surfaceContainerHigh = Color(0xFFEDE7E3),
    surfaceContainerHighest = Color(0xFFE8E1DD),
    outline = Color(0xFF867461),
    outlineVariant = Color(0xFFD8C3AD),
    inverseSurface = Color(0xFF33302D),
    inverseOnSurface = Color(0xFFF6EFEB),
    inversePrimary = Color(0xFFFFB95F),
)

private val LuminaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp,
    ),
)

val MonoMd = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    lineHeight = 16.sp,
    fontFeatureSettings = "tnum",
)

val MonoSm = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 14.sp,
    fontFeatureSettings = "tnum",
)

private val LuminaShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun LuminaStudioTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) LuminaDarkColorScheme else LuminaLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.surface.toArgb()
            window.navigationBarColor = colorScheme.surface.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LuminaTypography,
        shapes = LuminaShapes,
        content = content,
    )
}
