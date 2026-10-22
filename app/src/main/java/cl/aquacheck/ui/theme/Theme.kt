package cl.aquacheck.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val AzulAqua = Color(0xFF006B8F)
val Turquesa = Color(0xFF00A6A6)
val FondoAqua = Color(0xFFF5F7F8)
val TextoAqua = Color(0xFF1F2933)
val Verde = Color(0xFF22C55E)
val Rojo = Color(0xFFEF4444)
val Ambar = Color(0xFFF59E0B)
val Gris = Color(0xFF64748B)
val AzulSuave = Color(0xFFE5F3F7)
val TurquesaSuave = Color(0xFFE4F7F5)

private val Colores = lightColorScheme(
    primary = AzulAqua,
    onPrimary = Color.White,
    primaryContainer = AzulSuave,
    onPrimaryContainer = AzulAqua,
    secondary = Turquesa,
    onSecondary = Color.White,
    secondaryContainer = TurquesaSuave,
    onSecondaryContainer = Color(0xFF005A5A),
    background = FondoAqua,
    onBackground = TextoAqua,
    surface = Color.White,
    onSurface = TextoAqua,
    surfaceVariant = Color(0xFFE8EEF1),
    onSurfaceVariant = Color(0xFF52616B),
    outline = Color(0xFFB7C5CC),
    outlineVariant = Color(0xFFD7E1E5),
    error = Rojo,
    onError = Color.White
)

private val Formas = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp)
)

@Composable
fun AquaCheckTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colores, shapes = Formas, content = content)
}
