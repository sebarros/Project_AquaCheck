package cl.aquacheck.ui.cuenta

// ARCHIVO: Cuenta del usuario: datos de la sesión, información de la aplicación y cierre de sesión.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.aquacheck.model.Usuario
import cl.aquacheck.ui.components.AquaBottomBar
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaLogo
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.Avatar
import cl.aquacheck.ui.components.BotonSecundario
import cl.aquacheck.ui.components.DatoFila
import cl.aquacheck.ui.components.DialogoConfirmar
import cl.aquacheck.ui.components.SeccionTitulo
import cl.aquacheck.ui.components.TabPrincipal
import cl.aquacheck.ui.components.accionCentral

@Composable
fun CuentaScreen(usuario: Usuario, onTab: (TabPrincipal) -> Unit, onAccion: () -> Unit, onSalir: () -> Unit) {
    var confirmarSalida by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { AquaTopBar("Cuenta") },
        bottomBar = { AquaBottomBar(TabPrincipal.CUENTA, usuario.rol.accionCentral(), onTab, onAccion) }
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AquaCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Avatar(usuario.nombre, tamano = 56.dp)
                    Column {
                        Text(usuario.nombre, style = MaterialTheme.typography.titleLarge)
                        Text(usuario.rol.etiqueta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DatoFila("Usuario", usuario.usuario, Icons.Outlined.Badge)
            }

            SeccionTitulo("Acerca de AquaCheck")
            AquaCard(espacio = 14.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { AquaLogo(ancho = 170.dp) }
                Text(
                    "Digitaliza el control de seguridad previo y posterior a las operaciones de buceo, " +
                        "con checklist TPR-24, evidencia fotográfica y trazabilidad de cada faena.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DatoFila("Versión", "1.0", Icons.Outlined.Info)
                DatoFila("Registros", "Guardados de forma segura en este dispositivo", Icons.Outlined.Storage)
                DatoFila("Evidencias", "Fotografías con sello de fecha y hora", Icons.Outlined.PhotoCamera)
            }

            BotonSecundario("Cerrar sesión", onClick = { confirmarSalida = true }, icono = Icons.AutoMirrored.Filled.Logout)
        }
    }

    if (confirmarSalida) DialogoConfirmar(
        titulo = "Cerrar sesión",
        texto = "Volverás a la pantalla de acceso. Los registros guardados se conservan.",
        textoConfirmar = "Cerrar sesión",
        peligroso = true,
        onConfirmar = { confirmarSalida = false; onSalir() },
        onCancelar = { confirmarSalida = false }
    )
}
