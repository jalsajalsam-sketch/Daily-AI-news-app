package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaLight,
    onPrimary = DeepSlateBg,
    primaryContainer = PeachDarkContainer,
    onPrimaryContainer = TerracottaLight,
    secondary = LightGreyText,
    onSecondary = DeepSlateBg,
    tertiary = Terracotta,
    background = DeepSlateBg,
    onBackground = LightCreamText,
    surface = Color(0xFF261E1D),
    onSurface = LightCreamText,
    surfaceVariant = Color(0xFF382A27),
    onSurfaceVariant = LightGreyText,
    outline = DarkGreyBorder,
    outlineVariant = PeachDarkContainer
)

private val LightColorScheme = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = Terracotta,
    secondary = SecondaryWarmGrey,
    onSecondary = Color.White,
    tertiary = SoftPeachBorder,
    background = BlushCreamBg,
    onBackground = DarkCharcoalText,
    surface = Color.White,
    onSurface = DarkCharcoalText,
    surfaceVariant = Color(0xFFFBF1EE),
    onSurfaceVariant = SecondaryWarmGrey,
    outline = SoftGreyBorder,
    outlineVariant = SoftPeachBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Set to false to showcase our custom professional brand palette consistently
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
