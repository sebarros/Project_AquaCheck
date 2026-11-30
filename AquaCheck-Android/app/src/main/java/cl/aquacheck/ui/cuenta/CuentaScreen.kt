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
import cl.aquacheck.ui.components.PerfilAvatar
import cl.aquacheck.ui.components.PantallaFormulario
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Place
import cl.aquacheck.model.Rol
import cl.aquacheck.ui.components.BotonSecundario
import cl.aquacheck.ui.components.DatoFila
import cl.aquacheck.ui.components.DialogoConfirmar
import cl.aquacheck.ui.components.SeccionTitulo
import cl.aquacheck.ui.components.TabPrincipal
import cl.aquacheck.ui.components.accionCentral

@Composable
fun CuentaScreen(usuario: Usuario, onTab: (TabPrincipal) -> Unit, onAccion: () -> Unit, onSalir: () -> Unit) {
    var confirmarSalida by remember { mutableStateOf(false) }
    var acercaDe by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = { AquaTopBar("Cuenta") },
        bottomBar = {
        AquaBottomBar(TabPrincipal.CUENTA, usuario.rol.accionCentral(), onTab, onAccion)
        }
    ) {
        padding ->
        PantallaFormulario(padding, acciones = {
            BotonSecundario("Cerrar sesión", onClick = { confirmarSalida = true }, icono = Icons.AutoMirrored.Filled.Logout)
            }) {
            AquaCard(fondo = MaterialTheme.colorScheme.primaryContainer, espacio = 8.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PerfilAvatar(usuario, tamano = 64.dp)
                    Column {
                        Text(usuario.nombre, style = MaterialTheme.typography.titleLarge)
                        Text(usuario.rol.etiqueta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Perfil de demostración", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            SeccionTitulo("Información profesional", "Información del perfil")
            AquaCard(espacio = 6.dp) {
                DatoFila("Usuario", usuario.usuario, Icons.Outlined.Badge)
                DatoFila("Organización", "AquaChile · Operaciones marítimas", Icons.Outlined.Business)
                DatoFila("Zona asignada", if (usuario.centroId != null) "Centro asignado #${usuario.centroId}" else "Puerto Montt · Los Lagos",
                    Icons.Outlined.Place)
                DatoFila("Correo de ejemplo", "${usuario.usuario}@example.com", Icons.Outlined.Email)
                DatoFila("Identificador", if (usuario.rol == Rol.SUPERVISOR) "AC-SUP-001" else "AC-JEF-001",
                    Icons.Outlined.Badge)
            }
            AquaCard(espacio = 4.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Acerca de AquaCheck", style = MaterialTheme.typography.titleSmall)
                        Text("Versión 2.0", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { acercaDe = !acercaDe }) { Text(if (acercaDe) "Ocultar" else "Ver más") }
                }
                if (acercaDe) {
                    Text("Control de seguridad previo y posterior a operaciones de buceo: checklist TPR-24, evidencia fotográfica y trazabilidad de cada faena.",
                        style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DatoFila("Versión", "1.0", Icons.Outlined.Info)
                    DatoFila("Registros", "Guardados en este dispositivo", Icons.Outlined.Storage)
                    DatoFila("Evidencias", "Fotografías con sello de fecha y hora", Icons.Outlined.PhotoCamera)
                }
            }
        }
    }

    if (confirmarSalida) DialogoConfirmar(
        titulo = "Cerrar sesión",
        texto = "Volverás a la pantalla de acceso. Los registros guardados se conservan.",
        textoConfirmar = "Cerrar sesión",
        peligroso = true,
        onConfirmar = {
        confirmarSalida = false;
        onSalir()
        },
        onCancelar = { confirmarSalida = false }
    )
}
