package cl.aquacheck.ui.components

 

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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.TextButton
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
         
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(numero.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.nombre.removeSuffix(" (evidencia)"), style = MaterialTheme.typography.titleSmall)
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

         
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(EstadoItem.CUMPLE, EstadoItem.OBSERVADO, EstadoItem.NO_CUMPLE).forEach { estado ->
                Box(Modifier.weight(1f)) {
                    OpcionEstado(
                        estado = estado,
                        seleccionado = item.estado == estado,
                        habilitado = habilitado,
                        onClick = { onEstado(estado) }
                    )
                }
            }
        }
        mensaje(Reglas.CampoItem.ESTADO)?.let { MensajeError(it) }

         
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
                    Text(if (Reglas.fotoObligatoria(item)) "Adjuntar fotografía *" else "Adjuntar fotografía", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp), textAlign = TextAlign.Center)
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
private fun OpcionEstado(estado: EstadoItem, seleccionado: Boolean, habilitado: Boolean, compacto: Boolean = false, onClick: () -> Unit) {
    val color = estado.colorOpcion()
    val fondo by animateColorAsState(if (seleccionado) color.copy(alpha = 0.10f) else Color.White, label = "fondo")
    val borde by animateColorAsState(if (seleccionado) color else MaterialTheme.colorScheme.outlineVariant, label = "bordeOpcion")
    val forma = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .alpha(if (!habilitado && !seleccionado) 0.5f else 1f)
            .clip(forma)
            .background(fondo)
            .border(BorderStroke(if (seleccionado) 1.5.dp else 1.dp, borde), forma)
            .selectable(selected = seleccionado, enabled = habilitado, onClick = onClick, role = Role.RadioButton)
            .then(if (compacto) Modifier.heightIn(min = 76.dp).fillMaxHeight() else Modifier.height(88.dp))
            .padding(horizontal = if (compacto) 3.dp else 8.dp, vertical = if (compacto) 5.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (compacto) Arrangement.spacedBy(4.dp, Alignment.CenterVertically) else Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            estado.iconoOpcion(),
            contentDescription = null,
            tint = if (seleccionado) color else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(if (compacto) 18.dp else 22.dp)
        )
        Text(
            estado.etiqueta,
            style = if (compacto) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
            fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Medium,
            color = if (seleccionado) color else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            maxLines = if (compacto) 3 else 2
        )
    }
}

/** Una fila por participante; cada selección y fotografía se guarda por ID. */
@Composable
fun ChecklistCamposCompactos(
    item: ItemChequeo,
    tituloParticipante: String?,
    errores: List<Reglas.ErrorItem>,
    focoObservacion: FocusRequester,
    onEstado: (EstadoItem) -> Unit,
    onObservacion: (String) -> Unit,
    onAdjuntar: () -> Unit,
    habilitado: Boolean = true
) {
    fun mensaje(campo: Reglas.CampoItem) = errores.firstOrNull { it.campo == campo }?.mensaje
    var texto by rememberSaveable(item.id) { mutableStateOf(item.observacion) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (tituloParticipante != null) {
            Text(tituloParticipante, style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(EstadoItem.CUMPLE, EstadoItem.OBSERVADO, EstadoItem.NO_CUMPLE).forEach { estado ->
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    OpcionEstado(estado, item.estado == estado, habilitado, compacto = true, onClick = { onEstado(estado) })
                }
            }
        }
        mensaje(Reglas.CampoItem.ESTADO)?.let { MensajeError(it) }
        if (item.estado == EstadoItem.OBSERVADO || item.estado == EstadoItem.NO_CUMPLE) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it.take(MAX_OBSERVACION); onObservacion(texto) },
                modifier = Modifier.fillMaxWidth().focusRequester(focoObservacion),
                readOnly = !habilitado,
                minLines = 2,
                label = { Text("Observación") },
                isError = mensaje(Reglas.CampoItem.OBSERVACION) != null,
                supportingText = mensaje(Reglas.CampoItem.OBSERVACION)?.let { error -> { Text(error) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp)
            )
        }
        val adjunta = item.fotoUri.isNotBlank()
        val obligatoria = Reglas.fotoObligatoria(item)
        if (!adjunta && !obligatoria) {
            if (habilitado) TextButton(onClick = onAdjuntar, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Icon(Icons.Outlined.AddAPhoto, null, modifier = Modifier.size(18.dp))
                Text("  Añadir foto opcional", style = MaterialTheme.typography.labelMedium)
            }
        } else Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (adjunta) {
                AsyncImage(model = item.fotoUri, contentDescription = "Evidencia de ${item.nombre}",
                    contentScale = ContentScale.Crop, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)))
            } else Icon(Icons.Outlined.AddAPhoto, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text(if (adjunta) "Foto adjunta" else if (obligatoria) "Foto obligatoria" else "Foto opcional",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (mensaje(Reglas.CampoItem.FOTO) != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            }
            if (habilitado) TextButton(onClick = onAdjuntar) { Text(if (adjunta) "Cambiar" else "Tomar foto") }
        }
        mensaje(Reglas.CampoItem.FOTO)?.let { MensajeError(it) }
    }
}

@Composable
fun MensajeError(texto: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp).padding(top = 2.dp))
        Text(texto, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}
