package cl.aquacheck.ui.revision

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import kotlinx.coroutines.delay
import java.time.LocalTime

private fun etiqueta(f: FaenaRemota) = when(f.evaluacion?.resultado) { "CUMPLE" -> if(f.cerrado && f.evaluacion?.aprobado == true) Resultado.CUMPLE.etiqueta else "Preliminar"; "OBSERVADO" -> "Con observaciones"; "REQUIERE_REVISION" -> "Bloqueada"; else -> "En proceso" }
private fun color(f: FaenaRemota) = when(f.evaluacion?.resultado) { "CUMPLE" -> if(f.cerrado && f.evaluacion?.aprobado == true) Verde else Ambar; "OBSERVADO" -> Ambar; "REQUIERE_REVISION" -> Rojo; else -> Gris }
private fun fecha(s: String?) = s?.replace('T',' ')?.take(16).orEmpty()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevisionScreen(usuario: Usuario, onVolver: (() -> Unit)?, onTab: (TabPrincipal) -> Unit = {}, onBuzos: () -> Unit = {}, idInicial: String? = null) {
    val app = LocalContext.current.applicationContext as AquaCheckApp
    val api = app.sesionRepository.actual()?.second ?: return
    val vm: RevisionViewModel = viewModel(key = "revision-${usuario.usuario}", factory = viewModelFactory { initializer { RevisionViewModel(RevisionRepository(api), reconciliar = { if (usuario.rol == Rol.SUPERVISOR) app.syncRepository.reconciliar(usuario.usuario, api, it) }, cargarCopia = { app.historialCompartido.actualizar(usuario, api).also { if (!it.desdeCache) app.buzoRepositorio.actualizarCatalogo(it.datos.buzos) } }, cargarDetalle = { app.historialCompartido.detalle(usuario, api, it) }, leerCopia = { app.historialCompartido.cache(usuario) }) } })
    val state by vm.state.collectAsStateWithLifecycle()
    var filtro by rememberSaveable { mutableStateOf("Todas") }
    var buscar by rememberSaveable { mutableStateOf("") }
    var mostrarBandeja by rememberSaveable { mutableStateOf(false) }
    val jefe = usuario.rol == Rol.JEFE_CENTRO
    LaunchedEffect(vm, idInicial) { if (idInicial != null) vm.abrir(idInicial) else vm.actualizar(); while(true) { delay(45000); if(vm.state.value.detalle == null && idInicial == null) vm.actualizar() } }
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
                titulo = if (detalle != null) "Detalle de faena" else if (inicioJefe) "AquaCheck" else if (jefe) "Historial de faenas" else "Faenas en línea",
                onVolver = volver,
                subtitulo = if (inicioJefe && detalle == null) "Seguridad operacional en buceo" else null,
                acciones = {
                    if (inicioJefe && detalle == null) {
                        IconButton(onClick = { abrirBandeja("Todas") }) {
                            Icon(Icons.Default.History, "Historial de faenas")
                        }
                    }
                    IconButton(onClick = { if (idInicial != null && detalle == null) vm.abrir(idInicial) else vm.actualizar() }, enabled = !state.cargando) {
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
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            if (state.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = Rojo, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall) }
            if (detalle != null) {
                if (state.detalleCache) Text("Copia local · Solo lectura", color = Ambar, modifier = Modifier.padding(12.dp))
                DetalleRevision(detalle, jefe, state.cargando || state.detalleCache, vm)
            } else if (idInicial != null) { if (!state.cargando) Text("Detalle no disponible. Actualiza con conexión.", modifier = Modifier.padding(16.dp)) }
            else if (inicioJefe) { cl.aquacheck.ui.components.EstadoHistorial(state.actualizado, state.desdeCache, state.cargando); InicioJefe(
                usuario = usuario,
                bandeja = state.bandeja,
                onBandeja = { abrirBandeja(it) },
                onBuzos = onBuzos,
                onDetalle = vm::abrir
            ) }
            else PullToRefreshBox(isRefreshing = state.cargando, onRefresh = vm::actualizar, modifier = Modifier.weight(1f)) { LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val b = state.bandeja
                val centros = b.centros.associate { it.id to it.nombre }
                val pendientes = b.faenas.count { it.evaluacion?.resultado == "OBSERVADO" }
                val alertas = b.alertas.count { it.estado == "PENDIENTE" }
                item { EstadoConexion(); cl.aquacheck.ui.components.EstadoHistorial(state.actualizado, state.desdeCache, state.cargando) }
                item { Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    AquaCard(Modifier.weight(1f), onClick={filtro="Observadas"}, fondo=Color(0xFFFFF8E8)) { Icon(Icons.Default.Warning,null,tint=Ambar); Text("$pendientes",style=MaterialTheme.typography.headlineMedium,color=Ambar); Text("Con observaciones",style=MaterialTheme.typography.labelMedium) }
                    AquaCard(Modifier.weight(1f), onClick={filtro="Alertas"}, fondo=AzulSuave) { Icon(Icons.Default.Notifications,null,tint=AzulOceano); Text("$alertas",style=MaterialTheme.typography.headlineMedium,color=AzulMarino); Text("Alertas pendientes",style=MaterialTheme.typography.labelMedium) }
                } }
                item { OutlinedTextField(buscar,{buscar=it},Modifier.fillMaxWidth(),singleLine=true,label={Text("Buscar faena o centro")},leadingIcon={Icon(Icons.Default.Search,null)},shape=RoundedCornerShape(16.dp)) }
                item { androidx.compose.foundation.lazy.LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) { items(listOf("Todas","Observadas","Bloqueadas","Alertas")) { t -> FilterChip(filtro==t,{filtro=t},{Text(t)}) } } }
                if(filtro=="Alertas") {
                    items(b.alertas.filter { it.motivo.contains(buscar,true) },key={it.id}) { a -> AquaCard { Text(a.motivo,style=MaterialTheme.typography.titleSmall); Text("${fecha(a.fecha)} · ${a.estado}",style=MaterialTheme.typography.labelSmall); Row { a.faenaId?.let { TextButton({vm.abrir(it)}) {Text("Ver faena")} }; if(jefe && a.estado=="PENDIENTE") TextButton({vm.revisar(a.id)},enabled=!state.cargando && !state.desdeCache) {Text("Marcar revisada")} } } }
                    if(b.alertas.isEmpty()) item { Text("Sin alertas disponibles") }
                } else {
                    val lista = b.faenas.filter { f -> (filtro=="Todas" || filtro=="Observadas" && f.evaluacion?.resultado=="OBSERVADO" || filtro=="Bloqueadas" && f.evaluacion?.resultado=="REQUIERE_REVISION") && listOf(f.datos.tipoFaena,centros[f.datos.centroId].orEmpty(),f.datos.supervisorBuceo).any{it.contains(buscar,true)} }.sortedByDescending { it.creada }
                    item { SeccionTitulo("Historial compartido", "${lista.size} registros del servidor") }
                    items(lista, key = { it.id }) { f ->
                        FaenaEnLineaCard(f, centros[f.datos.centroId].orEmpty()) { vm.abrir(f.id) }
                    }
                    if(lista.isEmpty()) item { Text("No hay registros para este filtro.",style=MaterialTheme.typography.bodyMedium) }
                }
            } }
        }
    }
}

@Composable
private fun InicioJefe(
    usuario: Usuario,
    bandeja: BandejaRemota,
    onBandeja: (String) -> Unit,
    onBuzos: () -> Unit,
    onDetalle: (String) -> Unit
) {
    val centros = bandeja.centros.associate { it.id to it.nombre }
    val nombreCentro = centros[usuario.centroId] ?: "Centro asignado"
    val registros = bandeja.faenas
    val conformes = registros.count { it.evaluacion?.resultado == "CUMPLE" }
    val observados = registros.count { it.evaluacion?.resultado == "OBSERVADO" }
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
                    Text("Revisa las faenas y las alertas de seguridad de tu centro.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = .9f), modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        item { EstadoConexion() }
        item { SeccionTitulo("Requieren tu atención", "Observaciones y alertas del centro") }
        item {
            AccesoJefe(Icons.Default.Warning, "Faenas con observaciones", "$observados registros con observaciones", Ambar, AzulSuave) { onBandeja("Observadas") }
        }
        item {
            AccesoJefe(Icons.Default.Notifications, "Alertas de seguridad", "$alertas alertas pendientes de revisión", if (alertas > 0) Ambar else AzulOceano) { onBandeja("Alertas") }
        }
        item { SeccionTitulo("Resumen de faenas", "${registros.size} registro(s) del servidor") }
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
                Text(if (conformes + observados + bloqueados == 0) "Aún no hay resultados registrados." else "Resultados de seguridad registrados en el servidor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            AccesoJefe(Icons.Default.History, "Historial de faenas", "Busca y filtra los registros de tu centro.") { onBandeja("Todas") }
        }
        item {
            AccesoJefe(Icons.Default.Groups, "Registro de buzos", "Fichas, matrícula y habilitación de cada buzo.", onClick = onBuzos)
        }
        item {
            SeccionTitulo("Actividad reciente", "Últimos registros del centro") {
                if (registros.isNotEmpty()) TextButton(onClick = { onBandeja("Todas") }) { Text("Ver todo") }
            }
        }
        if (registros.isEmpty()) item {
            EstadoVacio(Icons.Outlined.Description, "Aún no hay registros", "Las faenas sincronizadas de tu centro aparecerán aquí.")
        }
        items(registros.sortedByDescending { it.creada }.take(4), key = { it.id }) { f ->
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
private fun DetalleRevision(d: DetalleRemoto, jefe: Boolean, ocupado: Boolean, vm: RevisionViewModel) {
    val f = d.faena
    var comentario by remember(f.id,f.version) { mutableStateOf("") }
    var elegidos by remember(f.id,f.version) { mutableStateOf(setOf<Int>()) }
    val solicitar = jefe && d.revision.estado == "PENDIENTE_REVISION"
    val corregir = !jefe && d.revision.estado == "CORRECCION_SOLICITADA"
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { AquaCard(fondo=color(f).copy(alpha=.08f)) { Text(f.datos.tipoFaena,style=MaterialTheme.typography.titleLarge); Text(etiqueta(f),color=color(f),style=MaterialTheme.typography.titleMedium); Text(if (d.revision.estado == "CONFORME") Resultado.CUMPLE.etiqueta else d.revision.estado.replace('_',' '),style=MaterialTheme.typography.labelMedium); Text("Resultado académico; no autoriza una inmersión real.",style=MaterialTheme.typography.bodySmall) } }
        item { AquaCard { Text("Datos de la faena",style=MaterialTheme.typography.titleMedium); Text("${f.datos.empresaBuceo} · ${f.datos.profundidad} m"); Text("Supervisor: ${f.datos.supervisorBuceo}"); Text(fecha(f.creada)); f.evaluacion?.motivos?.forEach { Text("• $it",color=color(f),style=MaterialTheme.typography.bodySmall) } } }
        item { AquaCard { Text("Registro de revisión",style=MaterialTheme.typography.titleMedium); if(d.revision.estado == "DETALLE_NO_DESCARGADO") Text("Cronología y evidencias disponibles al conectar.") else if(d.revision.eventos.isEmpty()) Text("Sin revisiones registradas"); d.revision.eventos.forEach { e -> HorizontalDivider(); Text(e.accion.replace('_',' '),style=MaterialTheme.typography.labelMedium); Text(e.comentario); Text("${e.responsable} · ${fecha(e.fecha)}",style=MaterialTheme.typography.labelSmall) } } }
        if(solicitar || corregir) item { AquaCard { Text(if(solicitar) "Solicitar corrección" else "Documentar correcciones",style=MaterialTheme.typography.titleMedium); if(corregir) { Text("Selecciona solo los ítems no críticos realmente corregidos. El servidor vuelve a evaluar.",style=MaterialTheme.typography.bodySmall); if(f.datos.items.none { it.corregible() }) Text("No hay ítems corregibles por este flujo. Los antecedentes de salud y equipos críticos requieren un nuevo control; no se pueden omitir.",style=MaterialTheme.typography.bodySmall,color=Ambar); f.datos.items.forEachIndexed { i,it -> if(it.corregible()) Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(i in elegidos,{b -> elegidos=if(b) elegidos+i else elegidos-i},enabled=!ocupado); Column { Text(it.nombre); Text(it.observacion,style=MaterialTheme.typography.bodySmall) } } } }; OutlinedTextField(comentario,{if(it.length<=1000) comentario=it},Modifier.fillMaxWidth(),label={Text("Comentario (obligatorio)")},minLines=2); Button(onClick={if(solicitar) vm.solicitar(comentario) else vm.corregir(elegidos,comentario)},enabled=!ocupado&&comentario.trim().length>=5&&(solicitar||elegidos.isNotEmpty()),modifier=Modifier.fillMaxWidth()) {Text(if(solicitar) "Enviar al supervisor" else "Enviar y reevaluar")} } }
        item { AquaCard { Text("Análisis seguro del trabajo",style=MaterialTheme.typography.titleMedium); f.datos.pasos.forEachIndexed { i,p -> Text("${i+1}. ${p.descripcion}"); Text(p.medidaControl,style=MaterialTheme.typography.bodySmall) } } }
        item { AquaCard { Text("Salud de los buzos",style=MaterialTheme.typography.titleMedium); f.datos.participantes.forEach { p -> Text("Buzo #${p.buzoId} · ${p.funcion}"); Text(if(p.saludRegistrada) "Salud registrada · Pulso ${p.pulso ?: "—"} · Saturación ${p.saturacion ?: "—"}" else "Salud pendiente",style=MaterialTheme.typography.bodySmall) } } }
        item { AquaCard { Text("Checklist",style=MaterialTheme.typography.titleMedium); f.datos.items.forEach { i -> Text("${i.nombre} · ${i.estado}",style=MaterialTheme.typography.bodySmall); if(i.observacion.isNotBlank()) Text(i.observacion,style=MaterialTheme.typography.labelSmall) } } }
        item { ComparacionEvidencia(f.id, d.fotos) }
        item { AquaCard { Text("Bitácora post-inmersión",style=MaterialTheme.typography.titleMedium); if(f.bitacoras.isEmpty()) Text("Sin registro"); f.bitacoras.forEach { p -> Text("Buzo #${p.buzoId} · ${p.postCondicion}"); Text("Profundidad ${p.postProfundidad ?: "—"} m · Fondo ${p.postTiempo ?: "—"} min · Descenso ${p.postVelDescenso ?: "—"} · Ascenso ${p.postVelAscenso ?: "—"}",style=MaterialTheme.typography.bodySmall) } } }
    }
}
