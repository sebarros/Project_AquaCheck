package cl.aquacheck.ui.components

// ARCHIVO: Diálogo para elegir el formato de descarga y manejo de mensajes/archivos listos.

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.aquacheck.util.ArchivoExportado
import cl.aquacheck.util.Exportador
import cl.aquacheck.util.FormatoExport

@Composable
fun DialogoDescarga(onElegir: (FormatoExport) -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Descargar chequeo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Elige el formato del archivo:")
                OpcionFormato(Icons.Default.PictureAsPdf, "PDF", "Informe completo con fotos") { onElegir(FormatoExport.PDF) }
                OpcionFormato(Icons.Default.TableChart, "CSV (Excel)", "Tabla con el detalle del checklist") { onElegir(FormatoExport.CSV) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}

@Composable
private fun OpcionFormato(icono: androidx.compose.ui.graphics.vector.ImageVector, titulo: String, detalle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icono, null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(titulo, fontWeight = FontWeight.SemiBold)
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Muestra en el snackbar los mensajes del ViewModel y el aviso "archivo guardado" con la acción Abrir. */
@Composable
fun EfectosMensajes(
    mensaje: String?,
    archivo: ArchivoExportado?,
    snackbar: SnackbarHostState,
    onMensajeConsumido: () -> Unit,
    onArchivoConsumido: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(mensaje) {
        mensaje?.let {
            onMensajeConsumido()
            snackbar.showSnackbar(it)
        }
    }
    LaunchedEffect(archivo) {
        archivo?.let {
            onArchivoConsumido()
            val accion = snackbar.showSnackbar("Guardado en Descargas/AquaCheck", actionLabel = "Abrir", duration = SnackbarDuration.Long)
            if (accion == SnackbarResult.ActionPerformed) Exportador.abrir(context, it)
        }
    }
}
