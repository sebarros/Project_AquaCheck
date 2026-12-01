package cl.aquacheck.ui.revision

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.data.remote.*
import cl.aquacheck.model.*
import cl.aquacheck.ui.components.*
import cl.aquacheck.ui.theme.*
import cl.aquacheck.viewmodel.RevisionViewModel
import cl.aquacheck.ui.historial.SeccionDetalle
import cl.aquacheck.ui.historial.Dato
import cl.aquacheck.util.ChecklistBase
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.time.LocalTime

private fun etiqueta(f: FaenaRemota) = if (f.estadoRevision == "FINALIZADA_CON_ALERTAS") "Finalizada con alertas" else if (f.estadoRevision == "FINALIZADA") "Finalizada" else if (f.estadoRevision == "EN_EJECUCION") "En ejecución" else if (f.estadoRevision == "POST_PENDIENTE") "Post-chequeo pendiente" else if (f.estadoRevision == "AUTORIZADA") "Autorizada" else if (f.estadoRevision == "RECHAZADA") "Rechazada" else if (f.estadoRevision == "PENDIENTE_REVISION" && f.evaluacion?.aprobado == true) "Por autorizar" else when (f.evaluacion?.resultado) {
    "CUMPLE" -> if (f.cerrado && f.evaluacion?.aprobado == true) Resultado.CUMPLE.etiqueta else "Preliminar";
    "OBSERVADO" -> "Con observaciones";
    "REQUIERE_REVISION" -> "Bloqueada";
    else -> "En proceso"
}
private fun color(f: FaenaRemota) = if (f.estadoRevision == "FINALIZADA_CON_ALERTAS") Ambar else if (f.estadoRevision == "RECHAZADA") Rojo else when (f.evaluacion?.resultado) {
    "CUMPLE" -> if (f.cerrado && f.evaluacion?.aprobado == true) Verde else Ambar;
    "OBSERVADO" -> Ambar;
    "REQUIERE_REVISION" -> Rojo;
    else -> Gris
}
private fun fecha(s: String?) = s?.replace('T', ' ')?.take(16).orEmpty()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevisionScreen(usuario: Usuario, onVolver: (() -> Unit)?, onTab: (TabPrincipal) -> Unit = {}, onBuzos: () -> Unit = {},
    idInicial: String? = null, onPuertos: () -> Unit = {}, onNotificaciones: () -> Unit = {}) {
    val app = LocalContext.current.applicationContext as AquaCheckApp
    val api = app.sesionRepository.actual()?.second ?: return
    val vm: RevisionViewModel = viewModel(key = "revision-${usuario.usuario}", factory = viewModelFactory {
        initializer {
            RevisionViewModel(RevisionRepository(api), reconciliar = {
                if (usuario.rol == Rol.SUPERVISOR) app.syncRepository.reconciliar(usuario.usuario, api,
                    it)
                }, cargarCopia = {
                app.historialCompartido.actualizar(usuario, api).also {
                    if (!it.desdeCache) app.buzoRepositorio.actualizarCatalogo(it.datos.buzos)
                }
                }, cargarDetalle = { app.historialCompartido.detalle(usuario, api, it) }, leerCopia = { app.historialCompartido.cache(usuario) },
                cargarNovedades = { app.historialCompartido.novedades(usuario, api) })
        }
        })
    val state by vm.state.collectAsStateWithLifecycle()
    var filtro by rememberSaveable { mutableStateOf("Todas") }
    var buscar by rememberSaveable { mutableStateOf("") }
    var mostrarBandeja by rememberSaveable { mutableStateOf(false) }
    val jefe = usuario.rol == Rol.JEFE_CENTRO
    LaunchedEffect(vm, idInicial) {
        if (idInicial != null) vm.abrir(idInicial) else vm.actualizar();
        while (true) {
            delay(if (jefe) 8000 else 12000);
            if (vm.state.value.detalle == null && idInicial == null) vm.actualizarAutomatico()
        }
    }
    DisposableEffect(vm) { onDispose { vm.detenerActualizacionAutomatica() } }
    val detalle = state.detalle
    val esRaizJefe = jefe && onVolver == null
    val inicioJefe = esRaizJefe && !mostrarBandeja
    fun abrirBandeja(tipo: String) {
        filtro = tipo
        buscar = ""
        mostrarBandeja = true
    }
    val volver: (() -> Unit)? = when {
        detalle != null && idInicial != null -> onVolver
        detalle != null -> ({ vm.cerrar() })
        esRaizJefe && mostrarBandeja -> ({ mostrarBandeja = false })
        else -> onVolver
    }
    androidx.activity.compose.BackHandler(detalle != null || (esRaizJefe && mostrarBandeja)) {
        volver?.invoke()
    }
    Scaffold(
        topBar = {
        AquaTopBar(
            titulo = if (detalle != null) "Detalle de la faena" else if (inicioJefe) "AquaCheck" else if (jefe) "Historial de faenas" else "Faenas en línea",
            onVolver = volver,
            subtitulo = if (inicioJefe && detalle == null) "Seguridad operacional en buceo" else null,
            acciones = {
            if (inicioJefe && detalle == null) {
                BotonNotificaciones(state.bandeja.alertas, onNotificaciones)
                IconButton(onClick = { abrirBandeja("Todas") }) {
                    Icon(Icons.Default.History, "Historial de faenas")
                }
            }
            IconButton(onClick = {
                if (idInicial != null && detalle == null) vm.abrir(idInicial) else vm.actualizar()
                }, enabled = !state.cargando) {
                Icon(Icons.Default.Refresh, "Actualizar")
            }
            }
        )
        },
        bottomBar = {
        if (inicioJefe && detalle == null) {
            AquaBottomBar(TabPrincipal.INICIO, usuario.rol.accionCentral(), onTab) { abrirBandeja("Todas") }
        }
        }
    ) {
        padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            if (state.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let {
                Text(it, color = Rojo, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
            }
            if (detalle != null) {
                if (state.detalleCache) Text("Copia local · Solo lectura", color = Ambar, modifier = Modifier.padding(12.dp))
                DetalleRevision(detalle, state.bandeja, jefe, state.cargando || state.detalleCache, vm,
                    volver ?: vm::cerrar)
            } else if (idInicial != null) {
                if (!state.cargando) Text("Detalle no disponible. Actualiza con conexión.", modifier = Modifier.padding(16.dp))
            }
            else if (inicioJefe) {
                cl.aquacheck.ui.components.EstadoHistorial(state.actualizado, state.desdeCache, state.cargando);
                InicioJefe(
                    usuario = usuario,
                    bandeja = state.bandeja,
                    onBandeja = { abrirBandeja(it) },
                    onBuzos = onBuzos,
                    onDetalle = vm::abrir,
                    onPuertos = onPuertos
                )
            }
            else PullToRefreshBox(isRefreshing = state.cargando, onRefresh = vm::actualizar, modifier = Modifier.weight(1f)) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val b = state.bandeja
                    val centros = b.centros.associate { it.id to it.nombre }
                    val pendientes = b.faenas.count { it.evaluacion?.resultado == "OBSERVADO" }
                    val alertas = b.alertas.count { it.estado == "PENDIENTE" }
                    item {
                        EstadoConexion();
                        cl.aquacheck.ui.components.EstadoHistorial(state.actualizado, state.desdeCache,
                            state.cargando)
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AquaCard(Modifier.weight(1f), onClick = { filtro = "Observadas" }, fondo = Color(0xFFFFF8E8)) {
                                Icon(Icons.Default.Warning, null, tint = Ambar);
                                Text("$pendientes", style = MaterialTheme.typography.headlineMedium, color = Ambar);
                                Text("Con observaciones", style = MaterialTheme.typography.labelMedium)
                            }
                            AquaCard(Modifier.weight(1f), onClick = { filtro = "Alertas" }, fondo = AzulSuave) {
                                Icon(Icons.Default.Notifications, null, tint = AzulOceano);
                                Text("$alertas", style = MaterialTheme.typography.headlineMedium, color = AzulMarino);
                                Text("Alertas pendientes", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    item {
                        OutlinedTextField(buscar, { buscar = it }, Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("Buscar faena o centro") }, leadingIcon = { Icon(Icons.Default.Search,
                                null) }, shape = RoundedCornerShape(16.dp))
                    }
                    item {
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("Todas", "Por autorizar", "Observadas", "Bloqueadas", "Alertas")) { t -> FilterChip(filtro == t,
                                    { filtro = t }, { Text(t) }) }
                        }
                    }
                    if (filtro == "Alertas") {
                        items(b.alertas.filter { it.motivo.contains(buscar, true) }, key = { it.id }) {
                            a -> AquaCard {
                                Text(a.motivo, style = MaterialTheme.typography.titleSmall);
                                Text("${fecha(a.fecha)} · ${a.estado}", style = MaterialTheme.typography.labelSmall);
                                Row {
                                    a.faenaId?.let { TextButton({ vm.abrir(it) }) { Text("Ver faena") } };
                                    if (jefe && a.estado == "PENDIENTE") TextButton({ vm.revisar(a.id) },
                                        enabled = !state.cargando && !state.desdeCache) { Text("Marcar revisada") }
                                }
                            }
                        }
                        if (b.alertas.isEmpty()) item { Text("Sin alertas disponibles") }
                    } else {
                        val lista = b.faenas.filter {
                            f -> (filtro == "Todas" || filtro == "Por autorizar" && !f.cerrado && f.estadoRevision != "RECHAZADA" && f.evaluacion?.aprobado == true || filtro == "Observadas" && f.evaluacion?.resultado == "OBSERVADO" || filtro == "Bloqueadas" && f.evaluacion?.resultado == "REQUIERE_REVISION") && listOf(f.datos.tipoFaena,
                                centros[f.datos.centroId].orEmpty(), f.datos.supervisorBuceo).any { it.contains(buscar,
                                    true) }
                        }.sortedByDescending { it.creada }
                        item {
                            SeccionTitulo("Historial compartido", "${lista.size} registros del servidor")
                        }
                        items(lista, key = { it.id }) {
                            f ->
                            FaenaEnLineaCard(f, centros[f.datos.centroId].orEmpty()) { vm.abrir(f.id) }
                        }
                        if (lista.isEmpty()) item {
                            Text("No hay registros para este filtro.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InicioJefe(
    usuario: Usuario,
    bandeja: BandejaRemota,
    onBandeja: (String) -> Unit,
    onBuzos: () -> Unit,
    onDetalle: (String) -> Unit,
    onPuertos: () -> Unit
) {
    val centros = bandeja.centros.associate { it.id to it.nombre }
    val nombreCentro = centros[usuario.centroId] ?: "Centro asignado"
    val registros = bandeja.faenas
    val conformes = registros.count { it.cerrado && it.evaluacion?.resultado == "CUMPLE" }
    val observados = registros.count { it.evaluacion?.resultado == "OBSERVADO" }
    val pendientes = registros.count {
        !it.cerrado && it.estadoRevision != "RECHAZADA" && it.evaluacion?.aprobado == true
    }
    val bloqueados = registros.count { it.evaluacion?.resultado == "REQUIERE_REVISION" }
    val alertas = bandeja.alertas.count { it.estado == "PENDIENTE" }
    val saludo = when (LocalTime.now().hour) {
        in 5..11 -> "Buenos días"
        in 12..19 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(AzulMarino, AzulOceano)))
                .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PerfilAvatar(usuario, tamano = 56.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(saludo, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = .85f))
                    Text(usuario.nombre, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(usuario.rol.etiqueta, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = .85f))
                    Text(nombreCentro, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = .9f))
                    Text("Revisa las faenas y las alertas de seguridad de tu centro.", style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = .9f), modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        item { EstadoConexion() }
        item {
            AccesoJefe(Icons.Default.Info, "Consultar puerto", "Abrir SITPORT · DIRECTEMAR",
                onClick = onPuertos)
        }
        item { OleajeInicio(listOfNotNull(centros[usuario.centroId])) }
        item {
            SeccionTitulo("Requieren tu atención", "Observaciones y alertas del centro")
        }
        item {
            AccesoJefe(Icons.Default.CheckCircle, "Pendientes de autorización", "$pendientes pre-chequeos favorables sin decisión") { onBandeja("Por autorizar") }
        }
        item {
            AccesoJefe(Icons.Default.Warning, "Faenas con observaciones", "$observados registros con observaciones",
                Ambar, AzulSuave) { onBandeja("Observadas") }
        }
        item {
            AccesoJefe(Icons.Default.Notifications, "Alertas de seguridad", "$alertas alertas pendientes de revisión",
                if (alertas > 0) Ambar else AzulOceano) { onBandeja("Alertas") }
        }
        item {
            SeccionTitulo("Resumen de faenas", "${registros.size} registro(s) del servidor")
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CifraCard("Aptas", conformes, Verde, Icons.Default.CheckCircle, Modifier.weight(1f))
                CifraCard("Con obs.", observados, Ambar, Icons.Default.Warning, Modifier.weight(1f))
                CifraCard("Bloqueadas", bloqueados, Rojo, Icons.Default.ErrorOutline, Modifier.weight(1f))
            }
        }
        item {
            AquaCard {
                Text("Distribución de resultados", style = MaterialTheme.typography.labelLarge)
                BarraProporcion(listOf(conformes to Verde, observados to Ambar, bloqueados to Rojo))
                Text(if (conformes + observados + bloqueados == 0) "Aún no hay resultados registrados." else "Resultados de seguridad registrados en el servidor.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            AccesoJefe(Icons.Default.History, "Historial de faenas", "Busca y filtra los registros de tu centro.") { onBandeja("Todas") }
        }
        item {
            AccesoJefe(Icons.Default.Groups, "Registro de buzos", "Fichas, matrícula y habilitación de cada buzo.",
                onClick = onBuzos)
        }
        item {
            SeccionTitulo("Actividad reciente", "Últimos registros del centro") {
                if (registros.isNotEmpty()) TextButton(onClick = { onBandeja("Todas") }) { Text("Ver todo") }
            }
        }
        if (registros.isEmpty()) item {
            EstadoVacio(Icons.Outlined.Description, "Aún no hay registros", "Las faenas sincronizadas de tu centro aparecerán aquí.")
        }
        items(registros.sortedByDescending { it.creada }.take(4), key = { it.id }) {
            f ->
            FaenaEnLineaCard(f, centros[f.datos.centroId].orEmpty()) { onDetalle(f.id) }
        }
    }
}

@Composable
private fun AccesoJefe(
    icono: ImageVector,
    titulo: String,
    descripcion: String,
    tono: Color = AzulOceano,
    fondo: Color = Color.White,
    onClick: () -> Unit
) {
    AquaCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, fondo = fondo) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconoCirculo(icono, color = tono, tamano = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun FaenaEnLineaCard(f: FaenaRemota, centro: String, onClick: () -> Unit) {
    AquaCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconoCirculo(Icons.Outlined.Description, color(f), tamano = 38.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(f.datos.tipoFaena, style = MaterialTheme.typography.titleMedium)
                Text(centro, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(fecha(f.creada), style = MaterialTheme.typography.labelSmall)
                Text(etiqueta(f), style = MaterialTheme.typography.labelMedium, color = color(f))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun DetalleRevision(
    d: DetalleRemoto,
    bandeja: BandejaRemota,
    jefe: Boolean,
    ocupado: Boolean,
    vm: RevisionViewModel,
    onVolver: () -> Unit
) {
    val f = d.faena
    val datos = f.datos
    val centro = bandeja.centros.firstOrNull { it.id == datos.centroId }?.nombre ?: "Centro #${datos.centroId}"
    val catalogo = bandeja.buzos.associateBy { it.id }
    fun nombreBuzo(id: Long) = catalogo[id]?.nombre ?: "Buzo #$id"
    val resultado = f.evaluacion
    val estadoRevision = when (d.revision.estado) {
        "AUTORIZADA" -> "Autorización interna registrada"
        "FINALIZADA" -> "Finalizada"
        "FINALIZADA_CON_ALERTAS" -> "Finalizada con alertas"
        "EN_EJECUCION" -> "En ejecución"
        "POST_PENDIENTE" -> "Post-chequeo pendiente"
        "CONFORME" -> "Registro anterior a V2"
        "PENDIENTE_REVISION" -> "Pendiente de revisión"
        "CORRECCION_SOLICITADA" -> "Corrección solicitada"
        "DETALLE_NO_DESCARGADO" -> "Detalle pendiente de descargar"
        else -> d.revision.estado.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
    }
    val solicitar = jefe && d.revision.estado == "PENDIENTE_REVISION" && f.evaluacion?.resultado == "OBSERVADO"
    val decidir = jefe && d.revision.estado == "PENDIENTE_REVISION"
    val corregir = !jefe && d.revision.estado == "CORRECCION_SOLICITADA"
    val corregibles = datos.items.withIndex().filter { it.value.corregible() }
    var comentario by rememberSaveable(f.id, f.version) { mutableStateOf("") }
    var elegidos by remember(f.id, f.version) { mutableStateOf(setOf<Int>()) }
    var seccion by rememberSaveable(f.id) { mutableStateOf("") }
    var mostrarDecision by rememberSaveable(f.id) { mutableStateOf(false) }
    var puertoConfirmado by rememberSaveable(f.id, f.version) { mutableStateOf(false) }
    var referenciaPuerto by rememberSaveable(f.id, f.version) { mutableStateOf("") }
    val uriPuerto = androidx.compose.ui.platform.LocalUriHandler.current
    val lista = rememberLazyListState()
    val scope = rememberCoroutineScope()
    fun alternar(clave: String) { seccion = if (seccion == clave) "" else clave }
    val plantillas = remember { ChecklistBase.todas.associateBy { it.nombre } }

    Column(Modifier.fillMaxSize().imePadding()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = lista,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                AquaCard(fondo = MaterialTheme.colorScheme.primaryContainer, espacio = 6.dp) {
                    FolioFaena("AC-${f.id.take(8).uppercase()}")
                    Text(centro, style = MaterialTheme.typography.headlineSmall)
                    Text(datos.tipoFaena, style = MaterialTheme.typography.titleSmall)
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Dato("Fecha y hora", fecha(f.creada).ifBlank { "Sin fecha" }, Modifier.weight(1f))
                        Dato("Profundidad", "${datos.profundidad} m", Modifier.weight(1f))
                    }
                    Insignia(etiqueta(f), color(f))
                    Text(estadoRevision, style = MaterialTheme.typography.titleSmall)
                    Text("La evaluación no sustituye la autorización marítima ni profesional.", style = MaterialTheme.typography.bodySmall)
                    resultado?.motivos?.forEach {
                        motivo ->
                        Text("• $motivo", style = MaterialTheme.typography.bodySmall, color = color(f))
                    }
                }
            }
            item {
                SeccionTitulo("Información del registro", "Toca una sección para consultar sus datos")
            }
            item {
                SeccionDetalle("Revisión y observaciones", estadoRevision, seccion == "revision") { alternar("revision") }
            }
            if (seccion == "revision") item {
                AquaCard(espacio = 10.dp) {
                    Text(estadoRevision, style = MaterialTheme.typography.titleMedium)
                    if (d.revision.estado == "DETALLE_NO_DESCARGADO") {
                        Text("Cronología y evidencias disponibles al conectar.")
                    } else if (d.revision.eventos.isEmpty()) {
                        Text("Sin revisiones registradas", style = MaterialTheme.typography.bodySmall)
                    }
                    d.revision.eventos.forEach {
                        e ->
                        HorizontalDivider()
                        Text(e.accion.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleSmall)
                        Text(e.comentario, style = MaterialTheme.typography.bodyMedium)
                        Text("${e.responsable} · ${fecha(e.fecha)}", style = MaterialTheme.typography.labelSmall)
                    }
                    if (corregir) {
                        HorizontalDivider()
                        Text(if (solicitar || decidir) "Decisión del jefe de centro" else "Documentar correcciones",
                            style = MaterialTheme.typography.titleMedium)
                        if (ocupado) Text("Las acciones requieren una conexión y un registro actualizado.",
                            style = MaterialTheme.typography.bodySmall, color = Ambar)
                        if (corregir) {
                            Text("Selecciona solo los ítems no críticos realmente corregidos. El servidor vuelve a evaluar.",
                                style = MaterialTheme.typography.bodySmall)
                            if (corregibles.isEmpty()) Text("Los antecedentes de salud y equipos críticos requieren un nuevo control; no se pueden omitir.",
                                style = MaterialTheme.typography.bodySmall, color = Ambar)
                            corregibles.forEach {
                                (i, it) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(i in elegidos, { b -> elegidos = if (b) elegidos + i else elegidos - i },
                                        enabled = !ocupado)
                                    Column(Modifier.weight(1f)) {
                                        Text(it.nombre, style = MaterialTheme.typography.titleSmall)
                                        it.participanteId?.let {
                                            id -> Text(nombreBuzo(id), style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(it.observacion, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        if (corregir) {
                            OutlinedTextField(
                                comentario,
                                { if (it.length <= 1000) comentario = it },
                                Modifier.fillMaxWidth(),
                                enabled = !ocupado,
                                label = { Text("Comentario (obligatorio)") },
                                minLines = 2
                            )
                            BotonPrimario(if (solicitar) "Enviar al supervisor" else "Enviar y reevaluar",
                                onClick = {
                                    if (solicitar) vm.solicitar(comentario) else vm.corregir(elegidos, comentario)
                                },
                                habilitado = !ocupado && comentario.trim().length >= 5 && (solicitar || elegidos.isNotEmpty())
                            )
                        }

                    }
                }
            }
            if (datos.plan != null) item {
                AquaCard {
                    Text("Plan de inmersión", style = MaterialTheme.typography.titleMedium);
                    DatoFila("Asistente", datos.plan.asistente);
                    DatoFila("Tiempo previsto", "${datos.plan.tiempoPrevisto} min");
                    DatoFila("Tabla", datos.plan.tabla);
                    Text(datos.plan.referencia);
                    Text(if (datos.plan.confirmaciones in listOf(listOf("EQUIPO_CONFIRMADO_V3"), listOf("EQUIPO_CONFIRMADO_V4"), listOf("EQUIPO_CONFIRMADO_V5"), listOf("EQUIPO_CONFIRMADO_V6"))) "AST: comprensión confirmada por el equipo" else "Confirmaciones AST: ${datos.plan.confirmaciones.joinToString()}")
                }
            }
            item {
                SeccionDetalle("Datos de la faena", "Responsables y fechas", seccion == "datos") { alternar("datos") }
            }
            if (seccion == "datos") item {
                AquaCard(borde = color(f).copy(alpha = .45f), espacio = 12.dp) {
                    DatoFila("Centro", centro)
                    DatoFila("Tipo de faena", datos.tipoFaena)
                    DatoFila("Empresa de buceo", datos.empresaBuceo)
                    DatoFila("Supervisor de buceo", datos.supervisorBuceo)
                    DatoFila("Profundidad prevista", "${datos.profundidad} m")
                    DatoFila("Responsable del registro", f.supervisor)
                    DatoFila("Inicio del registro", fecha(f.creada).ifBlank { "No registrado" })
                    f.cierre?.let { DatoFila("Cierre del pre-chequeo", fecha(it)) }
                    DatoFila("Identificador del servidor", f.id)
                }
            }
            item {
                SeccionDetalle("Análisis seguro del trabajo", "${datos.pasos.size} pasos", seccion == "ast") { alternar("ast") }
            }
            if (seccion == "ast") item {
                AquaCard(espacio = 8.dp) {
                    Text(datos.tipoFaena, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    DatoFila("Comprensión del AST", if (datos.astEntiende) "Registrada" else "No confirmada")
                    DatoFila("Permisos de trabajo", if (datos.astPermisos) "Registrados" else "No confirmados")
                    if (datos.pasos.isEmpty()) Text("Sin pasos registrados")
                    datos.pasos.forEachIndexed {
                        i, p ->
                        HorizontalDivider()
                        Text("${i + 1}. ${p.descripcion}", style = MaterialTheme.typography.bodyMedium)
                        Text("Riesgo: ${p.riesgo.orEmpty().ifBlank { "No registrado" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Control: ${p.medidaControl.ifBlank { "No registrado" }}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                SeccionDetalle("Buzos de la faena", "${datos.participantes.size} participantes · Salud e inmersión",
                    seccion == "buzos") { alternar("buzos") }
            }
            if (seccion == "buzos") {
                if (datos.participantes.isEmpty()) item { AquaCard { Text("Sin participantes registrados") } }
                items(datos.participantes) {
                    p ->
                    AquaCard(espacio = 8.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(nombreBuzo(p.buzoId), style = MaterialTheme.typography.titleSmall)
                                val funcion = FuncionBuzo.entries.firstOrNull { it.name == p.funcion }?.etiqueta ?: p.funcion
                                val categoria = catalogo[p.buzoId]?.categoria?.let {
                                    c -> CategoriaBuzo.entries.firstOrNull { it.name == c }?.etiqueta ?: c
                                }
                                Text(listOfNotNull(funcion, categoria).joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Insignia(if (p.saludRegistrada) "Salud registrada" else "Salud pendiente",
                                if (p.saludRegistrada) AzulOceano else Gris)
                        }
                        if (p.saludRegistrada) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Dato("Temp.", p.temperatura?.let { "$it °C" } ?: "—", Modifier.weight(1f))
                                Dato("Presión", "${p.sistolica ?: "—"}/${p.diastolica ?: "—"}", Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Dato("SpO₂", p.saturacion?.let { "$it%" } ?: "—", Modifier.weight(1f))
                                Dato("Pulso", p.pulso?.let { "$it lpm" } ?: "—", Modifier.weight(1f))
                                p.glicemia?.let { Dato("Glicemia", "$it", Modifier.weight(1f)) }
                            }
                            DatoFila("Síntomas declarados", if (p.sintomas) "Sí" else "No")
                            DatoFila("Mal descanso", if (p.malDescanso) "Sí" else "No")
                            DatoFila("Alcohol o medicamentos", if (p.medicamentos) "Sí" else "No")
                            DatoFila("Hálito observado", if (p.halito) "Sí" else "No")
                        }
                    }
                }
            }
            item {
                SeccionDetalle("Checklist y evidencias", "${datos.items.size} verificaciones · ${d.fotos.size} fotografías", seccion == "check") { alternar("check") }
            }
            if (seccion == "check") {
                if (datos.items.isEmpty()) item { AquaCard { Text("Sin ítems registrados") } }
                datos.items.groupBy {
                    it.participanteId to (plantillas[it.nombre]?.categoria ?: "Otros controles")
                }.forEach {
                    (clave, grupo) ->
                    item {
                        val titulo = clave.first?.let { "${clave.second} · ${nombreBuzo(it)}" } ?: clave.second
                        Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp))
                    }
                    items(grupo) {
                        i ->
                        val estado = EstadoItem.entries.firstOrNull { it.name == i.estado }
                        AquaCard(contentPadding = PaddingValues(12.dp)) {
                            Text(i.nombre.removeSuffix(" (evidencia)"), style = MaterialTheme.typography.titleSmall)
                            if (i.observacion.isNotBlank()) Text(i.observacion, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Insignia(estado?.etiqueta ?: i.estado, estado?.color() ?: Gris)
                            val foto = d.fotos.firstOrNull { it.id == i.evidenciaId }
                            if (i.evidenciaId != null) EvidenciaEnPunto(f.id, i.evidenciaId, foto?.referenciaId != null)
                            else Text("Sin fotografía asociada", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (seccion == "check") {
                val vinculadas = datos.items.mapNotNull { it.evidenciaId }.toSet()
                val generales = d.fotos.filterNot { it.id in vinculadas }
                if (generales.isNotEmpty()) item { Text("Fotografías generales y otros registros", style = MaterialTheme.typography.titleSmall) }
                items(generales, key = { "foto_${it.id}" }) { foto ->
                    AquaCard {
                        Text((foto.nombreItem ?: foto.equipo ?: "Fotografía").removeSuffix(" (evidencia)"), style = MaterialTheme.typography.titleSmall)
                        foto.participanteId?.let { Text(nombreBuzo(it), style = MaterialTheme.typography.bodySmall) }
                        EvidenciaEnPunto(f.id, foto.id, foto.referenciaId != null)
                    }
                }
            }
            item {
                SeccionDetalle("Bitácora post-inmersión", if (f.bitacoras.isEmpty()) "Sin registro" else "${f.bitacoras.size} registros de inmersión",
                    seccion == "post") { alternar("post") }
            }
            if (seccion == "post") {
                if (f.bitacoras.isEmpty()) item {
                    AquaCard {
                        Text("Aún no hay bitácora registrada en el servidor.")
                    }
                }
                items(f.bitacoras) {
                    p ->
                    AquaCard(espacio = 8.dp) {
                        Text(nombreBuzo(p.buzoId) + (p.numero?.takeIf { it > 0 }?.let { " · Inmersión $it" } ?: ""), style = MaterialTheme.typography.titleMedium)
                        p.intervaloSuperficieMin?.let { DatoFila("Intervalo en superficie", "$it min") }
                        DatoFila("Condición post-chequeo", p.postCondicion.ifBlank { "No registrada" })
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Dato("Profundidad", p.postProfundidad?.let { "$it m" } ?: "—", Modifier.weight(1f))
                            Dato("Tiempo de fondo", p.postTiempo?.let { "$it min" } ?: "—", Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Dato("Descenso", p.postVelDescenso?.let { "$it m/min" } ?: "—", Modifier.weight(1f))
                            Dato("Ascenso", p.postVelAscenso?.let { "$it m/min" } ?: "—", Modifier.weight(1f))
                        }
                        DatoFila("Origen del dato", p.origen)
                        if (p.observaciones.isNotBlank()) DatoFila("Observaciones", p.observaciones)
                    }
                }
            }
        }
        PieAcciones(Modifier.navigationBarsPadding()) {
            if (decidir) BotonPrimario("Decidir", onClick = { puertoConfirmado = false; referenciaPuerto = ""; mostrarDecision = true }, habilitado = !ocupado)
            if (corregir) BotonPrimario("Documentar correcciones", onClick = {
                seccion = "revision"
                scope.launch { lista.scrollToItem(2) }
            }, habilitado = !ocupado)
            BotonSecundario("Volver", onClick = onVolver)
        }
    }
    if (mostrarDecision) AlertDialog(
        onDismissRequest = { mostrarDecision = false },
        title = { Text("Decisión de la faena") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Selecciona la decisión. Para autorizar, confirma el estado real del puerto desde la fuente oficial.")
                if (resultado?.aprobado == true && datos.plan != null) {
                    BotonSecundario("Consultar SITPORT", onClick = { uriPuerto.openUri("https://sitport.directemar.cl/#/general") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = puertoConfirmado, onCheckedChange = { puertoConfirmado = it })
                        Text("Consulté SITPORT y confirmé que no existe restricción aplicable a esta faena.", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    }
                    if (puertoConfirmado) CampoTexto(referenciaPuerto, { referenciaPuerto = it.take(1000) }, "Referencia de la consulta oficial", lineas = 2, ayuda = "Indica el puerto, aviso o resolución consultada")
                }
                BotonPrimario("Autorizar", onClick = { mostrarDecision = false; vm.decidir("AUTORIZADA", "Autorización interna registrada", referenciaPuerto) }, habilitado = !ocupado && resultado?.aprobado == true && datos.plan != null && puertoConfirmado && referenciaPuerto.trim().length >= 8)
                if (solicitar) BotonSecundario("Solicitar correcciones", onClick = { mostrarDecision = false; vm.solicitar("Corrección solicitada de las observaciones registradas") }, habilitado = !ocupado)
                BotonSecundario("Rechazar", onClick = { mostrarDecision = false; vm.decidir("RECHAZADA", "Rechazo interno del jefe de centro") }, habilitado = !ocupado)
            }
        }, confirmButton = { TextButton(onClick = { mostrarDecision = false }) { Text("Cancelar") } }
    )

}
