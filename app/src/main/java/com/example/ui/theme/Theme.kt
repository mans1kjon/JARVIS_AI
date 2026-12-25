package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JarvisColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = VoidBlack,
    primaryContainer = SapphireFill,
    onPrimaryContainer = ArcIce,
    secondary = ArcBlue,
    onSecondary = TextIcePrimary,
    secondaryContainer = HudSurfaceElevated,
    onSecondaryContainer = TextIcePrimary,
    tertiary = ListeningMint,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = TextIcePrimary,
    surface = DeepNavy,
    onSurface = TextIcePrimary,
    surfaceVariant = HudSurface,
    onSurfaceVariant = TextIceSecondary,
    outline = HudBorder,
    outlineVariant = HudBorderSubtle,
    error = AlertCrimson,
    onError = VoidBlack,
    errorContainer = AlertSurface,
    onErrorContainer = AlertCrimson
)

private val JarvisShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = JarvisTypography,
        shapes = JarvisShapes,
        content = content
    )
}
