package cl.aquacheck.ui.faena

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.BotonSecundario
import cl.aquacheck.ui.components.BotonTexto
import cl.aquacheck.ui.components.DatoFila
import cl.aquacheck.ui.components.DialogoDescarga
import cl.aquacheck.ui.components.EfectosMensajes
import cl.aquacheck.ui.components.IconoCirculo
import cl.aquacheck.ui.components.Insignia
import cl.aquacheck.ui.components.PieAcciones
import cl.aquacheck.ui.components.color
import cl.aquacheck.ui.theme.Ambar
import cl.aquacheck.ui.theme.AzulMarino
import cl.aquacheck.ui.theme.AzulOceano
import cl.aquacheck.ui.theme.Verde
import cl.aquacheck.util.Exportador
import cl.aquacheck.util.FormatoExport
import cl.aquacheck.viewmodel.PreChequeoViewModel

@Composable
fun ConfirmacionScreen(
    id: Long,
    onInicio: () -> Unit,
    onDetalle: () -> Unit,
    onPostChequeo: () -> Unit,
    vm: PreChequeoViewModel = viewModel()
) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val registro = state.registro
    var descargando by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val escala = remember { Animatable(0.7f) }
    LaunchedEffect(Unit) {
        escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }

    EfectosMensajes(state.mensaje, state.archivo, snackbar, vm::consumirMensaje, vm::consumirArchivo)

    var respaldado by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(registro?.id, registro?.cerrado) {
        if (registro != null && registro.cerrado && !respaldado) {
            respaldado = true
            vm.exportar(FormatoExport.PDF)
        }
    }

    val context = LocalContext.current
    LaunchedEffect(state.archivoCorreo) {
        state.archivoCorreo?.let { archivo ->
            Exportador.enviarPorCorreo(
                context,
                archivo,
                asunto = "AquaCheck · Pre-chequeo ${registro?.centro.orEmpty()} · ${registro?.fecha.orEmpty()}",
                cuerpo = "Se adjunta el informe del pre-chequeo de la faena (${registro?.centro.orEmpty()}, ${registro?.fecha.orEmpty()} ${registro?.hora.orEmpty()})."
            )
            vm.consumirArchivoCorreo()
        }
    }

    val tituloEstado = when {
        registro?.cerrado == true && registro.syncEstado == "SINCRONIZADO" -> "Pre-chequeo registrado"
        registro?.syncEstado == "POR_AUTORIZAR" -> "Esperando autorización"
        else -> "Registro guardado en el dispositivo"
    }
    val descripcionEstado = registro?.syncMensaje?.takeIf { it.isNotBlank() }
        ?: "Puedes revisar el detalle, exportar el informe o continuar luego con el post-chequeo."

    Scaffold(
        topBar = { AquaTopBar("Registro guardado") },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            PieAcciones(modifier = Modifier.navigationBarsPadding()) {
                BotonPrimario("Volver al inicio", onClick = onInicio, icono = Icons.Default.Home)
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(AzulMarino, AzulOceano)))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconoCirculo(
                    Icons.Default.CheckCircle,
                    if (registro?.cerrado == true) Verde else Ambar,
                    tamano = 56.dp,
                    modifier = Modifier.scale(escala.value)
                )
                Text(tituloEstado, style = MaterialTheme.typography.headlineSmall, color = Color.White, textAlign = TextAlign.Center)
                Text(
                    descripcionEstado,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = .92f),
                    textAlign = TextAlign.Center
                )
                registro?.resultado?.let {
                    if (registro.syncEstado == "SINCRONIZADO") Insignia(it.etiqueta, it.color())
                }
            }

            registro?.let { r ->
                AquaCard(Modifier.fillMaxWidth(), espacio = 10.dp) {
                    Text("Resumen de la faena", style = MaterialTheme.typography.titleLarge)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DatoFila("Centro", r.centro, Icons.Outlined.Description)
                    DatoFila("Buzos", r.buzo, Icons.Outlined.Person)
                    DatoFila("Supervisor", r.supervisor, Icons.Outlined.Badge)
                    DatoFila("Fecha y hora", "${r.fecha} · ${r.hora}", Icons.Outlined.AccessTime)
                }
            }

            AquaCard(Modifier.fillMaxWidth(), espacio = 12.dp) {
                Text("Acciones disponibles", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Descarga el respaldo, compártelo por correo o continúa con el cierre de la faena cuando corresponda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                BotonPrimario(
                    if (state.exportando) "Generando archivo…" else "Descargar chequeo",
                    onClick = { descargando = true },
                    icono = Icons.Default.Download,
                    habilitado = registro?.cerrado == true && registro.syncEstado == "SINCRONIZADO",
                    cargando = state.exportando
                )
                BotonSecundario(
                    "Enviar respaldo por correo",
                    onClick = { vm.enviarPorCorreo() },
                    icono = Icons.Default.Email,
                    habilitado = registro?.cerrado == true && registro.syncEstado == "SINCRONIZADO" && !state.exportando
                )
                BotonSecundario(
                    "Registrar post-chequeo",
                    onClick = onPostChequeo,
                    habilitado = registro?.cerrado == true && registro.syncEstado == "SINCRONIZADO"
                )
            }

            BotonSecundario("Ver detalle de la faena", onClick = onDetalle, icono = Icons.Outlined.Description)
        }
    }

    if (descargando) {
        DialogoDescarga(
            onElegir = {
                descargando = false
                vm.exportar(it)
            },
            onCancelar = { descargando = false }
        )
    }
}
