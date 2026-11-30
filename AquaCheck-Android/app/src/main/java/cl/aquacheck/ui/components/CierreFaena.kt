package cl.aquacheck.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import cl.aquacheck.model.Resultado

@Composable
fun CierreFaena(resultado: Resultado, disponible: Boolean, onEnviar: () -> Unit) {
    Column {
        if (resultado == Resultado.REQUIERE_REVISION) {
            Text("Bloqueada: incumplimiento crítico", color = MaterialTheme.colorScheme.error)
            BotonSecundario("Registrar alerta", onClick = onEnviar, habilitado = disponible)
        } else {
            Text("La evaluación no reemplaza la revisión del jefe de centro.")
            BotonPrimario("Enviar al jefe de centro", onClick = onEnviar, habilitado = disponible)
        }
    }
}
