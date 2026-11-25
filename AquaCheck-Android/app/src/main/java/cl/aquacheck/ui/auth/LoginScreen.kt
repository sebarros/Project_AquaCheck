package cl.aquacheck.ui.auth

// ARCHIVO: Inicio de sesión con validación de campos obligatorios.

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.aquacheck.ui.components.AquaMark
import cl.aquacheck.ui.theme.AzulMarino
import cl.aquacheck.ui.theme.AzulSuave
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.CampoTexto
import cl.aquacheck.viewmodel.SesionViewModel
import kotlinx.coroutines.flow.first

@Composable
fun LoginScreen(sesionVm: SesionViewModel, onIngreso: () -> Unit) {
    val state by sesionVm.uiState.collectAsStateWithLifecycle()
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as cl.aquacheck.AquaCheckApp
    var usuario by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { if (usuario.isBlank()) usuario = app.sesionRepository.ultimoUsuario.first() }
    var clave by remember { mutableStateOf("") }
    var verClave by rememberSaveable { mutableStateOf(false) }
    var intento by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.usuario) { if (state.usuario != null) onIngreso() }

    // Campos obligatorios: el mensaje aparece solo después de intentar ingresar
    val errorUsuario = if (intento && usuario.isBlank()) "Ingresa tu usuario" else null
    val errorClave = if (intento && clave.isBlank()) "Ingresa tu contraseña" else null

    fun ingresar() {
        intento = true
        if (usuario.isNotBlank() && clave.isNotBlank()) sesionVm.login(usuario, clave)
    }

    Scaffold(containerColor = Color.White) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(AzulSuave).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AquaMark(ancho = 68.dp)
                Text("AquaCheck", style = MaterialTheme.typography.headlineSmall, color = AzulMarino)
                Text("SEGURIDAD OPERACIONAL EN BUCEO", style = MaterialTheme.typography.labelSmall, color = AzulMarino)
            }
            Spacer(Modifier.height(18.dp))
            Text("Bienvenido", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Ingresa con tu cuenta para registrar y consultar los chequeos de seguridad.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
            )

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CampoTexto(
                    valor = usuario,
                    onCambio = { usuario = it },
                    etiqueta = "Usuario",
                    error = errorUsuario,
                    icono = Icons.Default.Person,
                    teclado = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
                CampoTexto(
                    valor = clave,
                    onCambio = { clave = it },
                    etiqueta = "Contraseña",
                    error = errorClave,
                    icono = Icons.Default.Lock,
                    teclado = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    onImeAction = { ingresar() },
                    transformacion = if (verClave) VisualTransformation.None else PasswordVisualTransformation(),
                    iconoFinal = {
                        IconButton(onClick = { verClave = !verClave }) {
                            Icon(
                                if (verClave) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (verClave) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    }
                )
            }

            state.error?.let { mensaje ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                    Text(mensaje, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(Modifier.height(18.dp))
            BotonPrimario("Ingresar", onClick = { ingresar() }, cargando = state.cargando)

            Spacer(Modifier.height(16.dp))
            Text(
                "AquaChile · Entorno académico",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }
    }
}
