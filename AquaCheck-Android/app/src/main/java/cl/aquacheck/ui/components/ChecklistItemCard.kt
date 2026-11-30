package cl.aquacheck.ui.components

// ARCHIVO: Tarjeta de un ítem del checklist: opciones Cumple / Observaciones / No cumple, observación y foto obligatoria.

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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

private fun EstadoItem.iconoOpcion(): ImageVector = when (this) {
    EstadoItem.CUMPLE -> Icons.Filled.CheckCircle
    EstadoItem.OBSERVADO -> Icons.Filled.Warning
    else -> Icons.Filled.Cancel
}

/**
* @param numero posición del ítem en el checklist (solo para mostrarla).
* @param errores errores a mostrar (vacío mientras el usuario no haya intentado continuar).
* @param onObservacion se llama en cada cambio del texto; el campo no depende de la base de datos para mostrarlo.
* @param habilitado en false el ítem queda de solo lectura (checklist ya registrado).
*/
@Composable
fun ChecklistItemCard(
    numero: Int,
    item: ItemChequeo,
    errores: List<Reglas.ErrorItem>,
    focoObservacion: FocusRequester,
    onEstado: (EstadoItem) -> Unit,
    onObservacion: (String) -> Unit,
    onAdjuntar: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    fun mensaje(campo: Reglas.CampoItem) = errores.firstOrNull { it.campo == campo }?.mensaje

    // El texto vive en estado local: lo que se ve nunca espera a Room (evita letras perdidas o repetidas).
    var texto by rememberSaveable(item.id) { mutableStateOf(item.observacion) }

    val tieneError = errores.isNotEmpty()
    val borde by animateColorAsState(
        if (tieneError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
        label = "borde"
    )

    AquaCard(
        modifier = modifier.animateContentSize(),
        borde = borde,
        espacio = 8.dp
    ) {
        // Encabezado: número, nombre y marca de punto crítico
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(numero.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.nombre, style = MaterialTheme.typography.titleSmall)
                if (item.critico) {
                    Insignia("Punto crítico", Rojo)
                    Text(
                        "Si algún elemento no cumple, bloquea la faena.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Cada grupo exige verificar todos sus elementos, sin marcado masivo.
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            opciones.forEach {
                estado ->
                FilterChip(
                    selected = item.estado == estado,
                    onClick = { onEstado(estado) },
                    enabled = habilitado,
                    label = {
                    Text(if (estado == EstadoItem.OBSERVADO) "Obs." else estado.etiqueta, style = MaterialTheme.typography.labelSmall)
                    },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = estado.colorOpcion().copy(alpha = .12f), selectedLabelColor = estado.colorOpcion())
                )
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
                readOnly = !habilitado,
                minLines = 3,
                label = { Text("Observación") },
                isError = mensaje(Reglas.CampoItem.OBSERVACION) != null,
                supportingText = {
                Text(mensaje(Reglas.CampoItem.OBSERVACION) ?: "${texto.length}/$MAX_OBSERVACION")
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }

        // Foto obligatoria (también cuando cumple), solo con la cámara
        Text(if (Reglas.fotoObligatoria(item)) "Evidencia fotográfica *" else "Evidencia fotográfica (opcional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (item.fotoUri.isBlank()) {
            val colorBorde = if (mensaje(Reglas.CampoItem.FOTO) != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
            Column(
                Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .drawBehind {
                drawRoundRect(
                    color = colorBorde,
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
                )
                }
                .clickable(enabled = habilitado, onClickLabel = "Tomar foto", onClick = onAdjuntar),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (habilitado) {
                    Icon(Icons.Outlined.AddAPhoto, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Tomar foto", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
                } else {
                    Text("Sin foto adjunta", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            Box(Modifier.fillMaxWidth().aspectRatio(2.2f).clip(RoundedCornerShape(14.dp))) {
                AsyncImage(
                    model = item.fotoUri,
                    contentDescription = "Evidencia de ${item.nombre}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(2.2f)
                )
                if (habilitado) Row(
                    Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable(onClickLabel = "Cambiar foto", onClick = onAdjuntar)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Cambiar", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
        mensaje(Reglas.CampoItem.FOTO)?.let { MensajeError(it) }
    }
}

@Composable
private fun OpcionEstado(estado: EstadoItem, seleccionado: Boolean, habilitado: Boolean, onClick: () -> Unit) {
    val color = estado.colorOpcion()
    val fondo by animateColorAsState(if (seleccionado) color.copy(alpha = 0.10f) else Color.White, label = "fondo")
    val borde by animateColorAsState(if (seleccionado) color else MaterialTheme.colorScheme.outlineVariant, label = "bordeOpcion")
    val forma = RoundedCornerShape(12.dp)
    Row(
        Modifier
        .fillMaxWidth()
        .alpha(if (!habilitado && !seleccionado) 0.5f else 1f)   // solo lectura: se destaca la opción elegida
        .clip(forma)
        .background(fondo)
        .border(BorderStroke(if (seleccionado) 1.5.dp else 1.dp, borde), forma)
        .selectable(selected = seleccionado, enabled = habilitado, onClick = onClick, role = Role.RadioButton)
        .heightIn(min = 48.dp)
        .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            estado.iconoOpcion(), contentDescription = null,
            tint = if (seleccionado) color else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(22.dp)
        )
        Text(
            estado.etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Normal,
            color = if (seleccionado) color else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        // Indicador de selección (tipo radio)
        Box(
            Modifier.size(20.dp).clip(CircleShape).border(BorderStroke(1.5.dp, if (seleccionado) color else MaterialTheme.colorScheme.outline), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (seleccionado) Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        }
    }
}

@Composable
fun MensajeError(texto: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp).padding(top = 2.dp))
        Text(texto, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}
