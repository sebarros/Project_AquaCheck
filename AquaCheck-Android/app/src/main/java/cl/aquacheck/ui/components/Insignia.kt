package cl.aquacheck.ui.components

// ARCHIVO: Insignias de estado y colores del semáforo (verde, ámbar, rojo) para ítems, resultados y salud.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.NivelSalud
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.model.Resultado
import cl.aquacheck.ui.theme.Ambar
import cl.aquacheck.ui.theme.Gris
import cl.aquacheck.ui.theme.Rojo
import cl.aquacheck.ui.theme.Verde

fun EstadoItem.color(): Color = when (this) {
    EstadoItem.CUMPLE -> Verde
    EstadoItem.OBSERVADO -> Ambar
    EstadoItem.NO_CUMPLE -> Rojo
    EstadoItem.NO_APLICA, EstadoItem.PENDIENTE -> Gris
}

fun Resultado.color(): Color = when (this) {
    Resultado.CUMPLE -> Verde
    Resultado.OBSERVADO -> Ambar
    Resultado.REQUIERE_REVISION -> Rojo
}

fun NivelSalud.color(): Color = when (this) {
    NivelSalud.OK -> Verde
    NivelSalud.ALERTA -> Ambar
    NivelSalud.CRITICO -> Rojo
}

/** Color del estado general de un registro (gris mientras está en proceso). */
fun PreChequeo.colorEstado(): Color = if (syncEstado in listOf("LEGADO", "PENDIENTE", "POST_PENDIENTE",
        "ERROR")) Ambar else resultado?.color() ?: Gris

/** Etiqueta con punto de color y fondo suave, para estados y resultados. */
@Composable
fun Insignia(texto: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = color.copy(alpha = 0.10f), shape = RoundedCornerShape(50)) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(color))
            Text(texto, color = color, style = MaterialTheme.typography.labelMedium)
        }
    }
}
