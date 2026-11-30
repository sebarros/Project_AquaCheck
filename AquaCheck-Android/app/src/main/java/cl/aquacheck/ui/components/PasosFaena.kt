package cl.aquacheck.ui.components

// ARCHIVO: Indicador de pasos del flujo de una faena (Faena, AST, Checklist, Salud, Resultado).

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background

private val PASOS = listOf("Faena", "AST", "Checklist", "Salud", "Resultado")

/** @param actual paso en curso, de 1 a 5. Los anteriores se muestran completados. */
@Composable
fun PasosFaena(actual: Int, modifier: Modifier = Modifier) {
    val primario = MaterialTheme.colorScheme.primary
    val linea = MaterialTheme.colorScheme.outlineVariant
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        PASOS.forEachIndexed {
            indice, nombre ->
            val numero = indice + 1
            val hecho = numero < actual
            val enCurso = numero == actual
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(
                    modifier = Modifier.size(24.dp),
                    shape = CircleShape,
                    color = if (hecho || enCurso) primario else Color.White,
                    border = if (hecho || enCurso) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (hecho) Icon(Icons.Default.Check, contentDescription = "Completado", tint = Color.White,
                            modifier = Modifier.size(15.dp))
                        else Text(
                            numero.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (enCurso) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    nombre,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (enCurso) FontWeight.Bold else FontWeight.Medium,
                    color = if (hecho || enCurso) primario else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (numero < PASOS.size) {
                Box(
                    Modifier
                    .weight(1f)
                    .padding(top = 11.dp, start = 4.dp, end = 4.dp)
                    .height(2.dp)
                    .background(if (hecho) primario else linea)
                )
            }
        }
    }
}
