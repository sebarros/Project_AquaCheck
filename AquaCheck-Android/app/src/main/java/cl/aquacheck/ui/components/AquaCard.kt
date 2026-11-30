package cl.aquacheck.ui.components

// ARCHIVO: Bloques base de diseño: tarjeta con borde fino, títulos de sección, filas de datos e iconos.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Tarjeta blanca con borde fino (sin sombras pesadas). Si recibe [onClick] es tocable. */
@Composable
fun AquaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borde: Color = MaterialTheme.colorScheme.outlineVariant,
    fondo: Color = Color.White,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    espacio: Dp = 8.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val forma = RoundedCornerShape(18.dp)
    val interior: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth().padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(espacio),
            content = content
        )
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = forma, color = fondo, border = BorderStroke(1.dp,
                borde), shadowElevation = 2.dp, content = interior)
    } else {
        Surface(modifier = modifier, shape = forma, color = fondo, border = BorderStroke(1.dp, borde),
            shadowElevation = 2.dp, content = interior)
    }
}

/** Título de sección con descripción opcional y una acción a la derecha (por ejemplo "Ver todo"). */
@Composable
fun SeccionTitulo(
    titulo: String,
    descripcion: String? = null,
    modifier: Modifier = Modifier,
    accion: @Composable (() -> Unit)? = null
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            if (descripcion != null) {
                Text(descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        accion?.invoke()
    }
}

/** Icono dentro de un círculo suave: se usa en tarjetas, listas y estados vacíos. */
@Composable
fun IconoCirculo(
    icono: ImageVector,
    color: Color = MaterialTheme.colorScheme.primary,
    tamano: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Surface(modifier.size(tamano), shape = CircleShape, color = color.copy(alpha = 0.12f)) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.padding(tamano * 0.25f))
    }
}

/** Fila "etiqueta + valor" con icono opcional, para tarjetas de datos. */
@Composable
fun DatoFila(etiqueta: String, valor: String, icono: ImageVector? = null, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (icono != null) IconoCirculo(icono, tamano = 32.dp)
        Column(Modifier.weight(1f)) {
            Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** Círculo con iniciales (perfil del usuario). */
@Composable
fun Avatar(nombre: String, tamano: Dp = 44.dp, modifier: Modifier = Modifier) {
    val iniciales = nombre.trim().split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    Surface(modifier.size(tamano), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
        Box(contentAlignment = Alignment.Center) {
            Text(iniciales, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
