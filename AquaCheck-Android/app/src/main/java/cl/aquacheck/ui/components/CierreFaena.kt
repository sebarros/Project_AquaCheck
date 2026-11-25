package cl.aquacheck.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import cl.aquacheck.model.Resultado

@Composable
fun CierreFaena(resultado: Resultado, disponible: Boolean, onEnviar: () -> Unit) {
    Column {
        if (resultado != Resultado.CUMPLE) Text("Cierre bloqueado: requiere revisión", color = MaterialTheme.colorScheme.error)
        BotonPrimario("Solicitar cierre", onClick = onEnviar, habilitado = disponible && resultado == Resultado.CUMPLE)
        if (resultado != Resultado.CUMPLE) BotonSecundario("Registrar alerta", onClick = onEnviar, habilitado = disponible)
    }
}
