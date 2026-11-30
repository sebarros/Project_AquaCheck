package cl.aquacheck.ui.faena

// ARCHIVO: Confirmación del registro guardado, con descarga del informe y accesos rápidos.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Badge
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
import androidx.compose.ui.draw.scale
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
import cl.aquacheck.ui.components.color
import cl.aquacheck.ui.theme.Verde
import cl.aquacheck.util.Exportador
import cl.aquacheck.util.FormatoExport
import cl.aquacheck.viewmodel.PreChequeoViewModel

@Composable
fun ConfirmacionScreen(id: Long, onInicio: () -> Unit, onDetalle: () -> Unit, onPostChequeo: () -> Unit,
    vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val registro = state.registro
    var descargando by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    // El check aparece con un pequeño rebote al entrar
    val escala = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) {
        escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }

    EfectosMensajes(state.mensaje, state.archivo, snackbar, vm::consumirMensaje, vm::consumirArchivo)

    // Respaldo automático: al registrar la faena se guarda un PDF en Descargas/AquaCheck (una sola vez)
    var respaldado by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(registro?.id, registro?.cerrado) {
        if (registro != null && registro.cerrado && !respaldado) {
            respaldado = true
            vm.exportar(FormatoExport.PDF)
        }
    }

    // Envío del informe por correo (abre el selector de apps de correo con el PDF adjunto)
    val context = LocalContext.current
    LaunchedEffect(state.archivoCorreo) {
        state.archivoCorreo?.let {
            archivo ->
            Exportador.enviarPorCorreo(
                context, archivo,
                asunto = "AquaCheck · Pre-chequeo ${registro?.centro.orEmpty()} · ${registro?.fecha.orEmpty()}",
                cuerpo = "Se adjunta el informe del pre-chequeo de la faena (${registro?.centro.orEmpty()}, ${registro?.fecha.orEmpty()} ${registro?.hora.orEmpty()})."
            )
            vm.consumirArchivoCorreo()
        }
    }

    Scaffold(
        topBar = { AquaTopBar("Registro guardado") },
        snackbarHost = { SnackbarHost(snackbar) }
    ) {
        padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconoCirculo(Icons.Default.CheckCircle, if (registro?.cerrado == true) Verde else cl.aquacheck.ui.theme.Ambar,
                tamano = 52.dp, modifier = Modifier.scale(escala.value))
            Text(if (registro?.cerrado == true && registro.syncEstado == "SINCRONIZADO") "Pre-chequeo validado" else if (registro?.syncEstado == "POR_AUTORIZAR") "Pendiente de autorización" else "Registro recibido localmente",
                style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(
                registro?.syncMensaje?.takeIf { it.isNotBlank() } ?: "Pendiente de sincronizar. No representa aprobación.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (registro != null) {
                AquaCard(Modifier.fillMaxWidth(), espacio = 6.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(registro.centro, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (registro.syncEstado == "SINCRONIZADO") registro.resultado?.let { Insignia(it.etiqueta,
                                it.color()) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DatoFila("Buzos", registro.buzo, Icons.Outlined.Person)
                    DatoFila("Supervisor", registro.supervisor, Icons.Outlined.Badge)
                    DatoFila("Fecha y hora", "${registro.fecha} · ${registro.hora}", Icons.Outlined.AccessTime)
                }
            }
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
            BotonSecundario("Registrar post-chequeo", onClick = onPostChequeo, habilitado = registro?.cerrado == true && registro.syncEstado == "SINCRONIZADO")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonTexto("Ver detalle", onClick = onDetalle, modifier = Modifier.weight(1f))
                BotonTexto("Volver al inicio", onClick = onInicio, modifier = Modifier.weight(1f))
            }
        }
    }

    if (descargando) {
        DialogoDescarga(
            onElegir = {
            descargando = false;
            vm.exportar(it)
            },
            onCancelar = { descargando = false }
        )
    }
}
