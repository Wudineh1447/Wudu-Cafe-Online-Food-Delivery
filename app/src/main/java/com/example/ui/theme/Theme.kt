package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SaffronGold,
    onSecondary = Color.White,
    secondaryContainer = HoneyContainer,
    onSecondaryContainer = OnHoneyContainer,
    tertiary = SageSuccess,
    onTertiary = Color.White,
    tertiaryContainer = SageSuccessContainer,
    onTertiaryContainer = Color(0xFF0A321F),
    background = CreamBackground,
    onBackground = EspressoDark,
    surface = Color.White,
    onSurface = EspressoDark,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = RoastBrown,
    outline = WarmBorder,
    error = CrimsonError,
    errorContainer = CrimsonErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB59D),
    onPrimary = Color(0xFF5F1602),
    primaryContainer = Color(0xFF8C3113),
    onPrimaryContainer = TerracottaContainer,
    secondary = Color(0xFFFFB951),
    onSecondary = Color(0xFF452B00),
    secondaryContainer = Color(0xFF633F00),
    onSecondaryContainer = HoneyContainer,
    tertiary = Color(0xFF89D6AE),
    onTertiary = Color(0xFF003823),
    tertiaryContainer = Color(0xFF175139),
    onTertiaryContainer = SageSuccessContainer,
    background = EspressoDeep,
    onBackground = DarkCreamText,
    surface = DarkSurfaceCard,
    onSurface = DarkCreamText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFD9C5B8),
    outline = Color(0xFF563D32),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
)

private val BlackColorScheme = darkColorScheme(
    primary = Color(0xFFFFB59D),
    onPrimary = Color(0xFF5F1602),
    primaryContainer = Color(0xFF7D2A10),
    onPrimaryContainer = TerracottaContainer,
    secondary = Color(0xFFFFB951),
    onSecondary = Color(0xFF452B00),
    secondaryContainer = Color(0xFF573700),
    onSecondaryContainer = HoneyContainer,
    tertiary = Color(0xFF89D6AE),
    onTertiary = Color(0xFF003823),
    tertiaryContainer = Color(0xFF175139),
    onTertiaryContainer = SageSuccessContainer,
    background = PureBlackBg,
    onBackground = PureBlackText,
    surface = PureBlackCard,
    onSurface = PureBlackText,
    surfaceVariant = PureBlackSurfaceVariant,
    onSurfaceVariant = PureBlackMutedText,
    outline = PureBlackBorder,
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A)
)

val WuduShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WuduCafeTheme(
    darkTheme: Boolean = true,
    useBlackTheme: Boolean = false,
    useSystemFont: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        useBlackTheme -> BlackColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = wuduTypography(useSystemFont = useSystemFont),
        shapes = WuduShapes,
        content = content
    )
}

