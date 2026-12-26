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
    primary = YolkYellow,
    onPrimary = CharcoalBlack,
    primaryContainer = YolkYellowContainerDark,
    onPrimaryContainer = YolkYellowLight,

    secondary = WarmOrange,
    onSecondary = CharcoalBlack,
    secondaryContainer = WarmOrangeContainerDark,
    onSecondaryContainer = WarmOrangeLight,

    tertiary = FreshMintLight,
    onTertiary = CharcoalBlack,
    tertiaryContainer = FreshMintContainerDark,
    onTertiaryContainer = FreshMintLight,

    background = CharcoalBlack,
    onBackground = TextPrimaryDark,
    surface = CharcoalSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = TextSecondaryDark,
    outline = CharcoalBorder
)

private val LightColorScheme = lightColorScheme(
    primary = YolkYellowDark,
    onPrimary = Color.White,
    primaryContainer = YolkYellowContainerLight,
    onPrimaryContainer = CharcoalBlack,

    secondary = WarmOrange,
    onSecondary = Color.White,
    secondaryContainer = WarmOrangeContainerLight,
    onSecondaryContainer = CharcoalBlack,

    tertiary = FreshMint,
    onTertiary = Color.White,
    tertiaryContainer = FreshMintContainerLight,
    onTertiaryContainer = FreshMintDark,

    background = PastelCreamBackground,
    onBackground = TextPrimaryLight,
    surface = PastelWhiteSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = PastelCardSurface,
    onSurfaceVariant = TextSecondaryLight,
    outline = PastelSubtleBorder
)

@Composable
fun StockFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Keep custom yolk yellow/orange/mint brand aesthetic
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
