package cl.aquacheck.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.R
import cl.aquacheck.ui.components.AquaMark
import cl.aquacheck.ui.components.CampoTexto
import cl.aquacheck.ui.theme.AzulMarino
import cl.aquacheck.viewmodel.SesionViewModel
import kotlinx.coroutines.flow.first

private val FondoLogin = Color(0xFFF2F8FC)
private val OceanoLogin = Color(0xFF087DB8)
private val ProfundoLogin = Color(0xFF064773)

@Composable
fun LoginScreen(sesionVm: SesionViewModel, onIngreso: () -> Unit) {
    val state by sesionVm.uiState.collectAsStateWithLifecycle()
    val app = LocalContext.current.applicationContext as AquaCheckApp
    var usuario by rememberSaveable { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var verClave by rememberSaveable { mutableStateOf(false) }
    var intento by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (usuario.isBlank()) usuario = app.sesionRepository.ultimoUsuario.first()
    }
    LaunchedEffect(state.usuario) { if (state.usuario != null) onIngreso() }

    val errorUsuario = if (intento && usuario.isBlank()) "Ingresa tu usuario" else null
    val errorClave = if (intento && clave.isBlank()) "Ingresa tu contraseña" else null

    fun ingresar() {
        intento = true
        if (!state.cargando && usuario.isNotBlank() && clave.isNotBlank()) sesionVm.login(usuario, clave)
    }

    Scaffold(containerColor = FondoLogin) {
        padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding).imePadding()) {
            val altoDisponible = maxHeight
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = altoDisponible),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EncabezadoLogin()
                Spacer(Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.padding(horizontal = 20.dp).widthIn(max = 440.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE1EDF4)),
                    shadowElevation = 7.dp
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("Bienvenido", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                            color = AzulMarino)
                        Text("Ingresa con tu cuenta para continuar.", style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF526D82))
                        CampoTexto(
                            valor = usuario, onCambio = { usuario = it }, etiqueta = "Usuario",
                            error = errorUsuario, icono = Icons.Default.Person,
                            teclado = KeyboardType.Email, imeAction = ImeAction.Next
                        )
                        CampoTexto(
                            valor = clave, onCambio = { clave = it }, etiqueta = "Contraseña",
                            error = errorClave, icono = Icons.Default.Lock,
                            teclado = KeyboardType.Password, imeAction = ImeAction.Done,
                            onImeAction = { ingresar() },
                            transformacion = if (verClave) VisualTransformation.None else PasswordVisualTransformation(),
                            iconoFinal = {
                            IconButton(onClick = { verClave = !verClave }) {
                                Icon(if (verClave) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (verClave) "Ocultar contraseña" else "Mostrar contraseña")
                            }
                            }
                        )
                        state.error?.let {
                            mensaje ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF0F0)).padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                                Text(mensaje, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        val forma = RoundedCornerShape(30.dp)
                        Button(
                            onClick = { ingresar() }, enabled = !state.cargando,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(forma)
                            .background(Brush.horizontalGradient(listOf(OceanoLogin, ProfundoLogin))),
                            shape = forma,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White,
                                disabledContainerColor = Color(0xFFB9D3E1), disabledContentColor = Color.White)
                        ) {
                            if (state.cargando) {
                                CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Ingresando…")
                            } else {
                                Text("Ingresar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(10.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, null, tint = OceanoLogin, modifier = Modifier.size(17.dp))
                            Text("Acceso seguro por roles", style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF526D82))
                        }
                    }
                }
                Spacer(Modifier.weight(1f).heightIn(min = 16.dp))
                Text("AquaChile · Seguridad operacional", modifier = Modifier.padding(horizontal = 20.dp,
                        vertical = 10.dp),
                    style = MaterialTheme.typography.labelMedium, color = Color(0xFF526D82), textAlign = TextAlign.Center)
                OlasLogin(Modifier.fillMaxWidth().height(34.dp), Color(0xFFBDE7F8), Color(0xFF8ED3F1))
            }
        }
    }
}

@Composable
private fun EncabezadoLogin() {
    Box(Modifier.fillMaxWidth().background(ProfundoLogin)) {
        Image(painterResource(R.drawable.login_centro_marino), contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize(), alignment = Alignment.CenterEnd)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(
                Color(0xFF064773), Color(0xF0064F80), Color(0xB0096399), Color(0x35168BCB)))))
        Column(Modifier.widthIn(max = 560.dp).padding(start = 26.dp, end = 26.dp, top = 22.dp, bottom = 42.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White) {
                    AquaMark(ancho = 30.dp, modifier = Modifier.padding(7.dp))
                }
                Text("AquaChile", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(5.dp))
            Text("AquaCheck", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold,
                color = Color.White)
            Text("Control de seguridad para\noperaciones de buceo", style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFE0F4FF))
            Box(Modifier.padding(top = 3.dp).width(44.dp).height(5.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF8DDBFA)))
        }
        OlasLogin(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(32.dp), Color(0xFF60BCE4),
            FondoLogin)
    }
}

@Composable
private fun OlasLogin(modifier: Modifier, superior: Color, inferior: Color) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val ola = Path().apply {
            moveTo(0f, h * .25f)
            cubicTo(w * .32f, h * 1.25f, w * .62f, h * .12f, w, h * .05f)
            lineTo(w, h);
            lineTo(0f, h);
            close()
        }
        drawPath(ola, superior)
        val segunda = Path().apply {
            moveTo(0f, h * .55f)
            cubicTo(w * .35f, h * 1.35f, w * .7f, h * .4f, w, h * .3f)
            lineTo(w, h);
            lineTo(0f, h);
            close()
        }
        drawPath(segunda, inferior)
    }
}
