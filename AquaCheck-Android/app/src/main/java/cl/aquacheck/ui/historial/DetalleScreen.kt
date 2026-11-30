package cl.aquacheck.ui.historial

 

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.navigationBarsPadding
import cl.aquacheck.ui.components.PieAcciones
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.model.Participante
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.model.Rol
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.BotonSecundario
import cl.aquacheck.ui.components.DatoFila
import cl.aquacheck.ui.components.DialogoConfirmar
import cl.aquacheck.ui.components.DialogoDescarga
import cl.aquacheck.ui.components.EfectosMensajes
import cl.aquacheck.ui.components.IconoCirculo
import cl.aquacheck.ui.components.Insignia
import cl.aquacheck.ui.components.SeccionTitulo
import cl.aquacheck.ui.components.color
import cl.aquacheck.ui.components.colorEstado
import cl.aquacheck.ui.theme.Ambar
import cl.aquacheck.ui.theme.Gris
import cl.aquacheck.ui.theme.Rojo
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel
import coil.compose.AsyncImage

@Composable
fun DetalleScreen(
    id: Long,
    rol: Rol,
    onVolver: () -> Unit,
    onContinuar: () -> Unit,
    onPostChequeo: () -> Unit,
    onEliminado: () -> Unit,
    onInicio: () -> Unit,
    onRemoto: (String) -> Unit = {},
    vm: PreChequeoViewModel = viewModel()
) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    var eliminando by remember { mutableStateOf(false) }
    var descargando by remember { mutableStateOf(false) }
    var fotoAmpliada by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val registro = state.registro
    var seccion by rememberSaveable(id) { mutableStateOf("") }

    EfectosMensajes(state.mensaje, state.archivo, snackbar, vm::consumirMensaje, vm::consumirArchivo)

    Scaffold(
        topBar = { AquaTopBar("Detalle de la faena", onVolver) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
        if (registro != null) PieAcciones(Modifier.navigationBarsPadding()) {
            if (rol == Rol.SUPERVISOR && !registro.cerrado && registro.remotoId.isBlank()) {
                BotonPrimario("Continuar pre-chequeo", onClick = onContinuar)
            } else if (rol == Rol.SUPERVISOR && registro.cerrado && registro.syncEstado == "SINCRONIZADO" && !registro.postCompletado) {
                if (registro.confirmacionesAst == "EQUIPO_CONFIRMADO_V5" && registro.faseOperacion != "POST_PENDIENTE") {
                    BotonPrimario(if (registro.faseOperacion == "EN_EJECUCION") "Registrar fin de operación" else "Registrar inicio de operación", onClick = { vm.cambiarFaseOperacion(registro.faseOperacion != "EN_EJECUCION") }, cargando = state.exportando)
                    BotonSecundario("Registrar bitácora de una operación ya realizada", onClick = onPostChequeo)
                } else BotonPrimario("Registrar post-chequeo", onClick = onPostChequeo)
            }
            if (registro.remotoId.isNotBlank() && registro.syncEstado in setOf("POR_AUTORIZAR", "RECHAZADA",
                    "BLOQUEADO", "SINCRONIZADO")) BotonSecundario("Consultar revisión en línea", onClick = { onRemoto(registro.remotoId) })
            if (rol == Rol.SUPERVISOR && registro.syncEstado == "ERROR") BotonPrimario("Reintentar sincronización",
                onClick = vm::reintentarSync)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (rol == Rol.SUPERVISOR && !registro.cerrado && registro.remotoId.isBlank()) {
                    TextButton(onClick = { eliminando = true }, modifier = Modifier.weight(1f)) {
                        Text("Eliminar borrador", color = MaterialTheme.colorScheme.error)
                    }
                }
                if (registro.cerrado && registro.syncEstado == "SINCRONIZADO") {
                    BotonSecundario(
                        if (state.exportando) "Generando…" else "Descargar chequeo",
                        onClick = { descargando = true },
                        icono = Icons.Default.Download,
                        habilitado = !state.exportando,
                        modifier = Modifier.weight(1f)
                    )
                }
                BotonSecundario("Volver al inicio", onClick = onInicio, modifier = Modifier.weight(1f))
            }
        }
        }
    ) {
        padding ->
        if (registro == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                if (state.cargando) CircularProgressIndicator() else Text("Registro no encontrado")
            }
            return@Scaffold
        }
        val nombres = state.participantes.associate { it.id to it.nombre }
        fun alternar(clave: String) { seccion = if (seccion == clave) "" else clave }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                AquaCard(fondo = MaterialTheme.colorScheme.primaryContainer, espacio = 6.dp) {
                    Text("FOLIO AC-%05d".format(registro.id), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                    Text(registro.centro, style = MaterialTheme.typography.headlineSmall)
                    Text(registro.tipoFaena.ifBlank { "Faena en preparación" }, style = MaterialTheme.typography.titleMedium)
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Dato("Fecha y hora", "${registro.fecha} · ${registro.hora}", Modifier.weight(1f))
                        Dato("Profundidad", "${registro.profundidad} m", Modifier.weight(1f))
                    }
                    Text("Estado: ${cl.aquacheck.util.EstadoFaena.etiqueta(registro)}", style = MaterialTheme.typography.titleSmall)
                    Text("Sincronización: ${cl.aquacheck.util.EstadoFaena.sincronizacion(registro)}", style = MaterialTheme.typography.labelMedium)
                    if (registro.syncMensaje.isNotBlank()) Text(registro.syncMensaje, style = MaterialTheme.typography.bodySmall)
                    if (registro.syncEstado != "LEGADO") registro.resultado?.let {
                        Insignia(it.etiqueta, it.color())
                        Text(it.indicacion, style = MaterialTheme.typography.bodySmall, color = it.color())
                    } ?: Insignia("Borrador", Gris)
                }
            }
            item {
                SeccionTitulo("Información del registro", "Toca una sección para consultar sus datos")
            }
            item {
                SeccionDetalle("Datos de la faena", "Responsables y fechas", seccion == "datos") { alternar("datos") }
            }
            if (seccion == "datos") item { Cabecera(registro) }
            if (registro.asistente.isNotBlank()) {
                item { SeccionDetalle("Plan de inmersión", "Profundidad, tiempo y tabla", seccion == "plan") { alternar("plan") } }
                if (seccion == "plan") item {
                    AquaCard {
                        DatoFila("Tiempo previsto", "${registro.tiempoPrevisto} min")
                        DatoFila("Límite de referencia", "${registro.limiteReferencia} min")
                        DatoFila("Tabla", registro.tablaReferencia)
                        DatoFila("Referencia", registro.referenciaPlan)
                        DatoFila("Revisión", if (registro.planRevisado) "Registrada" else "Pendiente")
                    }
                }
            }
            if (registro.astCompletado) {
                item {
                    SeccionDetalle("Análisis seguro del trabajo", "${state.pasos.size} pasos", seccion == "ast") { alternar("ast") }
                }
                if (seccion == "ast") item {
                    AstResumen(registro, state.pasos)
                }
            }
            item {
                SeccionDetalle("Buzos de la faena", "${state.participantes.size} participantes · Salud e inmersión",
                    seccion == "buzos") { alternar("buzos") }
            }
            if (seccion == "buzos") items(state.participantes, key = { "buzo_${it.id}" }) { BuzoResumen(it,
                    registro.profundidad) }
            item {
                SeccionDetalle("Checklist DPR-24", "${state.items.size} puntos de revisión", seccion == "check") { alternar("check") }
            }
            if (seccion == "check") {
                state.items.groupBy { it.participanteId to it.categoria }.forEach {
                    (clave, lista) ->
                    item(key = "cat_${clave.first}_${clave.second}") {
                        val titulo = clave.first?.let { "${clave.second} · ${nombres[it].orEmpty()}" } ?: clave.second
                        Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp))
                    }
                    items(lista, key = { it.id }) { ItemResumen(it) { foto -> fotoAmpliada = foto } }
                }
            }
            item {
                SeccionDetalle("Evidencia fotográfica", "Fotografías generales del registro", seccion == "fotos") { alternar("fotos") }
            }
            if (seccion == "fotos") item {
                AquaCard {
                    EvidenciaFila("Equipo de buceo", registro.fotoEquipo) { fotoAmpliada = it }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    EvidenciaFila("Buzos equipados", registro.fotoBuzos) { fotoAmpliada = it }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    EvidenciaFila("Check pre-buceo firmado", registro.fotoCheck) { fotoAmpliada = it }
                }
            }
            if (seccion == "fotos" && registro.remotoId.isNotBlank()) item {
                cl.aquacheck.ui.components.ComparacionEvidencia(registro.remotoId)
            }
            if (registro.postCompletado && registro.postObservacion.isNotBlank()) {
                item {
                    SeccionDetalle("Observaciones de cierre", "Post-chequeo registrado", seccion == "post") { alternar("post") }
                }
                if (seccion == "post") item {
                    AquaCard {
                        Text(registro.postObservacion, style = MaterialTheme.typography.bodyMedium)
                        if (registro.postFecha != null) Text("Registrado el ${registro.postFecha} a las ${registro.postHora.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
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

    if (eliminando) {
        DialogoConfirmar(
            titulo = "Eliminar borrador",
            texto = "Se borrará esta faena y sus evidencias. ¿Continuar?",
            textoConfirmar = "Eliminar",
            peligroso = true,
            onConfirmar = {
            eliminando = false
            vm.eliminar(onEliminado)
            },
            onCancelar = { eliminando = false }
        )
    }

    fotoAmpliada?.let {
        foto ->
        Dialog(onDismissRequest = { fotoAmpliada = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f)).clickable { fotoAmpliada = null }) {
                AsyncImage(
                    model = foto,
                    contentDescription = "Evidencia ampliada",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(16.dp)
                )
                IconButton(onClick = { fotoAmpliada = null }, modifier = Modifier.align(Alignment.TopEnd).padding(top = 32.dp,
                        end = 8.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.White)
                }
            }
        }
    }
}

@Composable
internal fun SeccionDetalle(titulo: String, subtitulo: String, expandida: Boolean, onClick: () -> Unit) {
    AquaCard(onClick = onClick, fondo = if (expandida) MaterialTheme.colorScheme.primaryContainer else Color.White,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                val icono = when {
                    titulo.startsWith("Datos") -> Icons.Outlined.CalendarMonth
                    titulo.startsWith("Buzos") -> Icons.Outlined.Person
                    titulo.startsWith("Plan") -> Icons.Outlined.Straighten
                    titulo.startsWith("Checklist") || titulo.startsWith("Análisis") -> Icons.Outlined.Engineering
                    else -> Icons.Outlined.Badge
                }
                Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(if (expandida) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (expandida) "Ocultar $titulo" else "Ver $titulo", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun Cabecera(r: PreChequeo) {
    AquaCard(borde = r.colorEstado().copy(alpha = 0.45f), espacio = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(r.centro, style = MaterialTheme.typography.titleLarge)
                Text("Folio AC-%05d".format(r.id), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val resultado = r.resultado
            if (resultado != null) Insignia(resultado.etiqueta, resultado.color()) else Insignia("Borrador",
                Gris)
        }
        r.resultado?.let {
            Text(it.indicacion, style = MaterialTheme.typography.titleSmall, color = it.color())
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        DatoFila("Empresa de buceo", r.empresaBuceo, Icons.Outlined.Engineering)
        DatoFila("Supervisor de buceo", r.supervisorBuceo, Icons.Outlined.Person)
        if (r.asistente.isNotBlank()) DatoFila("Asistente de superficie", r.asistente, Icons.Outlined.Person)
        DatoFila("Profundidad prevista", "${r.profundidad} m", Icons.Outlined.Straighten)
        DatoFila("Responsable del registro", r.supervisor, Icons.Outlined.Badge)
        DatoFila("Inicio del registro", "${r.fecha} · ${r.hora}", Icons.Outlined.CalendarMonth)
        if (r.cierreFecha != null) DatoFila("Pre-chequeo registrado", "${r.cierreFecha} · ${r.cierreHora.orEmpty()}",
            Icons.Outlined.CalendarMonth)
    }
}

@Composable
private fun AstResumen(r: PreChequeo, pasos: List<cl.aquacheck.model.PasoAst>) {
    AquaCard(espacio = 8.dp) {
        Text("Análisis seguro del trabajo", style = MaterialTheme.typography.titleMedium)
        Text(r.tipoFaena, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        pasos.forEachIndexed {
            i, paso ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${i + 1}. ${paso.descripcion}", style = MaterialTheme.typography.bodyMedium)
                Text("Riesgo: ${paso.riesgo.ifBlank { "Sin registro" }}", style = MaterialTheme.typography.bodySmall)
                Text("Control: ${paso.medidaControl}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BuzoResumen(p: Participante, profundidadPrevista: Int) {
    val nivel = Reglas.nivelDe(p)
    AquaCard(espacio = 8.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.nombre, style = MaterialTheme.typography.titleSmall)
                Text("${p.funcion.etiqueta} · ${p.categoria.etiqueta}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (nivel != null) Insignia("Salud: ${nivel.etiqueta}", nivel.color()) else Insignia("Salud pendiente",
                Gris)
        }
        if (p.saludRegistrada) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Dato("Temp.", "${p.temperatura} °C", Modifier.weight(1f))
                Dato("Presión", "${p.sistolica}/${p.diastolica}", Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Dato("SpO₂", "${p.saturacion}%", Modifier.weight(1f))
                Dato("Pulso", "${p.pulso} lpm", Modifier.weight(1f))
                p.glicemia?.let { Dato("Glicemia", "$it", Modifier.weight(1f)) }
            }
            Reglas.motivosDe(p).forEach {
                Text("• ${it.texto}", style = MaterialTheme.typography.bodySmall, color = it.nivel.color())
            }
        }
        if (p.postRegistrado) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            cl.aquacheck.util.BitacoraLocal.leer(p).forEach { b ->
                Text(if (b.numero == 0) "Superficie" else "Inmersión ${b.numero ?: 1}", style = MaterialTheme.typography.titleSmall)
                DatoFila("Condición", b.postCondicion)
                if (b.postProfundidad != null) Text("Profundidad ${b.postProfundidad} m · Fondo ${b.postTiempo} min · Descenso ${b.postVelDescenso} m/min · Ascenso ${b.postVelAscenso} m/min", style = MaterialTheme.typography.bodySmall)
                b.intervaloSuperficieMin?.let { DatoFila("Intervalo en superficie", "$it min") }
                if (b.observaciones.isNotBlank()) DatoFila("Observación", b.observaciones)
            }
        }
    }
}

@Composable
internal fun Dato(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(10.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun EvidenciaFila(titulo: String, foto: String, onFoto: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (foto.isNotBlank()) {
            AsyncImage(
                model = foto,
                contentDescription = titulo,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).clickable(onClickLabel = "Ampliar foto") { onFoto(foto) }
            )
        } else {
            IconoCirculo(Icons.Default.ErrorOutline, Ambar, tamano = 56.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall)
            Text(if (foto.isNotBlank()) "Fotografía registrada" else "Sin fotografía", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ItemResumen(item: ItemChequeo, onFoto: (String) -> Unit) {
    AquaCard(contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (item.fotoUri.isNotBlank()) {
                AsyncImage(
                    model = item.fotoUri,
                    contentDescription = "Evidencia de ${item.nombre}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).clickable(onClickLabel = "Ampliar foto") { onFoto(item.fotoUri) }
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.nombre, style = MaterialTheme.typography.titleSmall)
                if (item.observacion.isNotBlank()) {
                    Text(item.observacion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Insignia(item.estado.etiqueta, item.estado.color())
            }
        }
    }
}
