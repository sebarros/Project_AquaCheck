package cl.aquacheck.ui.theme

// ARCHIVO: Tema Material 3 de AquaCheck: fondo blanco y colores de la marca.

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Todos los "surfaceContainer" se fijan en blanco: Material 3 los usa para tarjetas, barra de navegación,
 * diálogos y menús, y sin esto tomarían tonos grisáceos del esquema base y romperían el fondo blanco.
 */
private val Colores = lightColorScheme(
    primary = AzulAccion,
    onPrimary = Color.White,
    primaryContainer = AzulSuave,
    onPrimaryContainer = AzulMarino,
    secondary = AzulAccion,
    onSecondary = Color.White,
    secondaryContainer = TurquesaSuave,
    onSecondaryContainer = Color(0xFF075D68),
    tertiary = AzulMarino,
    onTertiary = Color.White,
    background = Color.White,
    onBackground = Tinta,
    surface = Color.White,
    onSurface = Tinta,
    surfaceVariant = Niebla,
    onSurfaceVariant = TintaSuave,
    surfaceTint = Color.Transparent,
    surfaceBright = Color.White,
    surfaceDim = Niebla,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Niebla,
    outline = LineaFuerte,
    outlineVariant = Linea,
    error = Rojo,
    onError = Color.White,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Rojo,
    inverseSurface = Tinta,
    inverseOnSurface = Color.White,
    inversePrimary = Color(0xFF9CC7F5),
    scrim = Color(0xFF000000)
)

private val Formas = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AquaCheckTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colores, typography = Typography, shapes = Formas, content = content)
}
