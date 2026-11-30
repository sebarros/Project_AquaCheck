package cl.aquacheck.ui.components

// ARCHIVO: Diálogo para elegir el formato de descarga y manejo de mensajes/archivos listos.

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import cl.aquacheck.ui.theme.Rojo
import cl.aquacheck.util.ArchivoExportado
import cl.aquacheck.util.Exportador
import cl.aquacheck.util.FormatoExport

@Composable
fun DialogoDescarga(onElegir: (FormatoExport) -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = {
        Text("Descargar chequeo", style = MaterialTheme.typography.titleLarge)
        },
        text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Elige el formato del archivo:", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OpcionFormato(Icons.Default.PictureAsPdf, Rojo, "PDF", "Informe completo con fotos") { onElegir(FormatoExport.PDF) }
            OpcionFormato(Icons.Default.TableChart, Color(0xFF15803D), "CSV (Excel)", "Tabla con el detalle del checklist") { onElegir(FormatoExport.CSV) }
        }
        },
        confirmButton = {},
        dismissButton = {
        TextButton(onClick = onCancelar) {
            Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        }
    )
}

@Composable
private fun OpcionFormato(icono: ImageVector, color: Color, titulo: String, detalle: String, onClick: () -> Unit) {
    AquaCard(Modifier.fillMaxWidth(), onClick = onClick, contentPadding = PaddingValues(14.dp), espacio = 0.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconoCirculo(icono, color)
            Column {
                Text(titulo, style = MaterialTheme.typography.titleSmall)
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
    // Primero se muestra el aviso y recién al terminar se limpia el estado. Si se limpiara antes,
    // el cambio de clave del LaunchedEffect cancelaría este bloque y el snackbar (con su acción
    // "Abrir") desaparecería al instante, sin que el usuario llegara a verlo.
    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbar.showSnackbar(it)
            onMensajeConsumido()
        }
    }
    LaunchedEffect(archivo) {
        archivo?.let {
            val destino = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "Descargas/AquaCheck"
            } else {
                "Download/AquaCheck (carpeta de la app)"
            }
            val accion = snackbar.showSnackbar("Guardado en $destino", actionLabel = "Abrir", duration = SnackbarDuration.Long)
            if (accion == SnackbarResult.ActionPerformed) Exportador.abrir(context, it)
            onArchivoConsumido()
        }
    }
}
