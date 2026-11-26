package cl.aquacheck.ui.auth

// ARCHIVO: Inicio de sesión con validación de campos obligatorios.

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.aquacheck.ui.components.AquaMark
import cl.aquacheck.ui.theme.AzulMarino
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

    Scaffold(containerColor = Color(0xFFF3F8FC)) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier.widthIn(max = 440.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(AzulMarino, Color(0xFF168BCB))))
            ) {
                Canvas(Modifier.matchParentSize()) {
                    drawCircle(Color.White.copy(alpha = 0.07f), size.width * 0.47f, Offset(size.width, 0f))
                    drawCircle(Color.White.copy(alpha = 0.09f), size.width * 0.30f, Offset(0f, size.height))
                    drawCircle(Color.White.copy(alpha = 0.06f), size.width * 0.19f, Offset(size.width * 0.88f, size.height * 0.9f))
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 17.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
                        Box(Modifier.padding(horizontal = 13.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                            AquaMark(ancho = 60.dp)
                        }
                    }
                    Text("AquaCheck", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Seguridad operacional en buceo", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE0F4FF), textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFDCEAF2)),
                shadowElevation = 2.dp
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text("ACCESO AL SISTEMA", style = MaterialTheme.typography.labelSmall, color = Color(0xFF087DB8), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Bienvenido", style = MaterialTheme.typography.headlineSmall, color = AzulMarino, fontWeight = FontWeight.Bold)
                    Text("Ingresa con tu cuenta para continuar.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))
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
                            Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF0F0)).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                            Text(mensaje, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(Modifier.height(14.dp))
            BotonPrimario("Ingresar", onClick = { ingresar() }, cargando = state.cargando, icono = Icons.Default.ArrowForward)
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AzulMarino, modifier = Modifier.size(15.dp))
                Text("Acceso con cuenta asignada", style = MaterialTheme.typography.labelMedium, color = AzulMarino)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "AquaChile · Entorno académico",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }
    }
}
