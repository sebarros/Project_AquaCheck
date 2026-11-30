package cl.aquacheck.ui.components

// ARCHIVO: Indicadores de resumen: tarjeta de cifra, barra de proporciones y estado vacío.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Cifra grande con su etiqueta y un icono de color. */
@Composable
fun CifraCard(titulo: String, valor: Int, color: Color, icono: ImageVector, modifier: Modifier = Modifier) {
    AquaCard(modifier = modifier, contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        espacio = 8.dp) {
        IconoCirculo(icono, color, tamano = 34.dp)
        Text(valor.toString(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Barra horizontal dividida en partes proporcionales a [partes] (valor, color). Gris si no hay datos. */
@Composable
fun BarraProporcion(partes: List<Pair<Int, Color>>, modifier: Modifier = Modifier) {
    val total = partes.sumOf { it.first }
    Row(
        modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.outlineVariant),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (total > 0) {
            partes.filter { it.first > 0 }.forEach {
                (valor, color) ->
                Row(Modifier.weight(valor.toFloat()).height(10.dp).background(color)) {}
            }
        }
    }
}

/** Estado vacío: icono suave, título y una explicación breve. */
@Composable
fun EstadoVacio(icono: ImageVector, titulo: String, detalle: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconoCirculo(icono, MaterialTheme.colorScheme.primary, tamano = 56.dp)
        Text(titulo, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(detalle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center)
    }
}
