package cl.aquacheck.ui.components

// ARCHIVO: Tarjeta de un ítem del checklist (pensada para una grilla de 2 columnas).

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.ui.theme.Ambar
import cl.aquacheck.ui.theme.Rojo
import cl.aquacheck.ui.theme.Verde
import cl.aquacheck.util.Reglas
import coil.compose.AsyncImage

/** Las tres opciones que ve el usuario. */
private val opciones = listOf(EstadoItem.CUMPLE, EstadoItem.OBSERVADO, EstadoItem.NO_CUMPLE)

private const val MAX_OBSERVACION = 300

private fun EstadoItem.colorOpcion(): Color = when (this) {
    EstadoItem.CUMPLE -> Verde
    EstadoItem.OBSERVADO -> Ambar
    else -> Rojo
}

/**
 * @param errores errores a mostrar (vacío mientras el usuario no haya intentado continuar).
 * @param onObservacion se llama en cada cambio del texto; el campo no depende de la base de datos para mostrarlo.
 */
@Composable
fun ChecklistItemCard(
    item: ItemChequeo,
    errores: List<Reglas.ErrorItem>,
    focoObservacion: FocusRequester,
    onEstado: (EstadoItem) -> Unit,
    onObservacion: (String) -> Unit,
    onAdjuntar: () -> Unit,
    modifier: Modifier = Modifier
) {
    fun mensaje(campo: Reglas.CampoItem) = errores.firstOrNull { it.campo == campo }?.mensaje

    // El texto vive en estado local: lo que se ve nunca espera a Room (evita letras perdidas o repetidas).
    var texto by rememberSaveable(item.id) { mutableStateOf(item.observacion) }

    val tieneError = errores.isNotEmpty()
    val borde by animateColorAsState(
        if (tieneError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
        label = "borde"
    )

    Card(
        modifier = modifier.animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(if (tieneError) 1.5.dp else 1.dp, borde)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                item.nombre,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (item.critico) Insignia("Punto crítico", Rojo)

            // Opciones: Cumple / Observaciones / No cumple
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                opciones.forEach { estado ->
                    OpcionEstado(estado.etiqueta, estado.colorOpcion(), item.estado == estado) { onEstado(estado) }
                }
            }
            mensaje(Reglas.CampoItem.ESTADO)?.let { MensajeError(it) }

            // Observación: aparece solo cuando hace falta explicar algo
            AnimatedVisibility(
                visible = item.estado == EstadoItem.OBSERVADO || item.estado == EstadoItem.NO_CUMPLE,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = texto,
                    onValueChange = {
                        texto = it.take(MAX_OBSERVACION)
                        onObservacion(texto)
                    },
                    modifier = Modifier.fillMaxWidth().focusRequester(focoObservacion),
                    minLines = 3,
                    label = { Text("Observación") },
                    isError = mensaje(Reglas.CampoItem.OBSERVACION) != null,
                    supportingText = { Text(mensaje(Reglas.CampoItem.OBSERVACION) ?: "${texto.length}/$MAX_OBSERVACION") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Foto obligatoria (también cuando cumple)
            Text("Evidencia *", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (item.fotoUri.isBlank()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.5f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            1.5.dp,
                            if (mensaje(Reglas.CampoItem.FOTO) != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(onClickLabel = "Adjuntar foto", onClick = onAdjuntar),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.AddAPhoto, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Adjuntar foto", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            } else {
                Box(Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(14.dp))) {
                    AsyncImage(
                        model = item.fotoUri,
                        contentDescription = "Evidencia de ${item.nombre}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1.5f)
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable(onClickLabel = "Cambiar foto", onClick = onAdjuntar),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.CameraAlt, "Cambiar foto", tint = Color.White, modifier = Modifier.size(18.dp)) }
                }
            }
            mensaje(Reglas.CampoItem.FOTO)?.let { MensajeError(it) }
        }
    }
}

@Composable
private fun OpcionEstado(texto: String, color: Color, seleccionado: Boolean, onClick: () -> Unit) {
    val fondo by animateColorAsState(if (seleccionado) color.copy(alpha = 0.16f) else Color.Transparent, label = "fondo")
    val borde by animateColorAsState(if (seleccionado) color else MaterialTheme.colorScheme.outlineVariant, label = "bordeOpcion")
    val forma = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(fondo)
            .border(if (seleccionado) 1.5.dp else 1.dp, borde, forma)
            .selectable(selected = seleccionado, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(if (seleccionado) color else color.copy(alpha = 0.35f)))
        Text(
            texto,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
fun MensajeError(texto: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp).padding(top = 2.dp))
        Text(texto, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}
