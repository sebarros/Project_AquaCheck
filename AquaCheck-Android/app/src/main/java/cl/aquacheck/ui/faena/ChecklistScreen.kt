package cl.aquacheck.ui.faena

 

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.model.EstadoItem
import androidx.compose.ui.text.style.TextAlign
import cl.aquacheck.ui.components.PieAcciones
import cl.aquacheck.model.SlotEvidencia
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.ChecklistCamposCompactos
import cl.aquacheck.ui.components.Insignia
import cl.aquacheck.ui.theme.Rojo
import cl.aquacheck.util.GrupoChecklist
import cl.aquacheck.util.agruparChecklist
import cl.aquacheck.ui.components.EvidenciaCard
import cl.aquacheck.ui.components.PasosFaena
import cl.aquacheck.ui.components.rememberCamara
import cl.aquacheck.util.ModoPresentacion
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

 
private sealed interface Fila {
    val clave: String

    data class Seccion(val clave_: String, val titulo: String, val completos: Int, val total: Int) : Fila {
        override val clave get() = "sec_$clave_"
    }

    data class Punto(val grupo: GrupoChecklist, val numero: Int) : Fila {
        override val clave get() = "item_${grupo.clave}"
    }

    data class Evidencia(val slot: SlotEvidencia) : Fila {
        override val clave get() = "evid_${slot.name}"
    }
}





private fun armarFilas(grupos: List<GrupoChecklist>): List<Fila> = buildList {
    var numero = 0
    grupos.groupBy { it.categoria }.forEach { (categoria, puntos) ->
        add(Fila.Seccion(categoria, categoria, puntos.count { grupo -> grupo.items.all { Reglas.erroresItem(it).isEmpty() } }, puntos.size))
        puntos.forEach { add(Fila.Punto(it, ++numero)) }
    }
    add(Fila.Seccion("evidencia", "Fotografías generales", 0, SlotEvidencia.entries.size))
    SlotEvidencia.entries.forEach { add(Fila.Evidencia(it)) }
}

@Composable
fun ChecklistScreen(id: Long, onVolver: () -> Unit, onContinuar: () -> Unit, vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val registro = state.registro

     
    val borradores = remember { mutableStateMapOf<Long, String>() }
    val focos = remember { mutableMapOf<Long, FocusRequester>() }
    var intentoContinuar by rememberSaveable { mutableStateOf(false) }

     
    var destino by rememberSaveable { mutableStateOf<String?>(null) }

     
     
    LaunchedEffect(state.mensaje) {
        state.mensaje?.let {
            snackbar.showSnackbar(it)
            vm.consumirMensaje()
        }
    }

    val abrirCamara = rememberCamara(
        onFoto = {
        archivo: File ->
        val d = destino
        when {
            d == null -> archivo.delete()
            d.startsWith("item:") -> vm.guardarFotoCamara(d.removePrefix("item:").toLong(), archivo)
            d.startsWith("slot:") -> vm.guardarFotoGeneral(SlotEvidencia.valueOf(d.removePrefix("slot:")), archivo)
            else -> archivo.delete()
        }
        },
        onError = { vm.mostrarMensaje("No se pudo abrir la cámara") }
    )

     
     
    val grupos = remember(state.items) { agruparChecklist(state.items) }
    val participantesPorId = remember(state.participantes) { state.participantes.associateBy { it.id } }
    val todasFilas = remember(grupos, state.cargando) {
        if (state.cargando) emptyList() else armarFilas(grupos)
    }
    var abiertas by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val filas = buildList<Fila> {
        var grupo = "";
        for(f in todasFilas) {
            if(f is Fila.Seccion) {
                grupo=f.clave_;
                add(f)
            } else if(grupo in abiertas) add(f)
        }
    }
     
    val bloqueado = registro?.let { it.cerrado || it.checklistConfirmado || it.remotoId.isNotBlank() } == true
    fun fotoDe(r: PreChequeo, slot: SlotEvidencia) = when (slot) {
        SlotEvidencia.EQUIPO -> r.fotoEquipo
        SlotEvidencia.BUZOS -> r.fotoBuzos
        SlotEvidencia.CHECK -> r.fotoCheck
    }
    val evidenciasListas = registro?.let {
        r -> SlotEvidencia.entries.count { fotoDe(r, it).isNotBlank() }
    } ?: 0
    val completos = grupos.count { grupo -> grupo.items.all { Reglas.erroresItem(it).isEmpty() } } + evidenciasListas
    val total = if (state.cargando || registro == null) 0 else grupos.size + SlotEvidencia.entries.size
    val verificacionesListas = state.items.count { Reglas.erroresItem(it).isEmpty() }
    val avance by animateFloatAsState(if (total == 0) 0f else (completos / total.toFloat()).coerceIn(0f, 1f), label = "avance")

     
    fun irAPendiente(primero: Reglas.ErrorItem?, faltante: SlotEvidencia?, enfocar: Boolean = false) {
        if (primero == null && faltante == null) return
        scope.launch {
            val categoria = if (primero != null) state.items.firstOrNull { it.id == primero.itemId }?.categoria else "evidencia"
            if (categoria == null) return@launch
            if (categoria !in abiertas) abiertas = ArrayList(abiertas + categoria)
            delay(150)
            var seccion = ""
            val visibles = todasFilas.filter { f ->
                if (f is Fila.Seccion) { seccion = f.clave_; true } else seccion in abiertas
            }
            val posicion = if (primero != null) visibles.indexOfFirst { it is Fila.Punto && it.grupo.items.any { item -> item.id == primero.itemId } }
                else visibles.indexOfFirst { it is Fila.Evidencia && it.slot == faltante }
            if (posicion >= 0) listState.animateScrollToItem(posicion)
            if (enfocar && primero?.campo == Reglas.CampoItem.OBSERVACION) {
                delay(150)
                runCatching { focos[primero.itemId]?.requestFocus() }
            }
        }
    }

    fun continuar() {
        val actual = registro ?: return
        if (state.cargando) return
        if (bloqueado) {
            onContinuar()
            return
        }
        if (state.items.isEmpty()) return
        intentoContinuar = true
        val errores = vm.erroresChecklist(borradores)
        val faltantes = SlotEvidencia.entries.filter { fotoDe(actual, it).isBlank() }
        val primero = errores.firstOrNull()
        if (primero == null && faltantes.isEmpty()) {
            vm.registrarChecklist(borradores, onContinuar)
            return
        }
        scope.launch {
            val texto = if (primero != null) {
                val persona = state.items.firstOrNull { it.id == primero.itemId }?.participanteId?.let { participantesPorId[it]?.nombre }
                "Faltan datos en «${primero.nombre}»${persona?.let { " · $it" }.orEmpty()}: ${primero.mensaje}"
            } else "Falta la evidencia fotográfica general."
            snackbar.showSnackbar(texto)
        }
        irAPendiente(primero, faltantes.firstOrNull(), enfocar = true)
    }

    Scaffold(
        topBar = {
        AquaTopBar("Checklist DPR-24", onVolver, acciones = {
             
            if (ModoPresentacion.ACTIVO && !bloqueado) {
                TextButton(onClick = onContinuar) {
                    Text("Saltar")
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.padding(start = 4.dp))
                }
            }
            })
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) {
        padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding().background(MaterialTheme.colorScheme.background), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PasosFaena(3)
                if (bloqueado) AquaCard(contentPadding = PaddingValues(10.dp), espacio = 4.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Checklist registrado", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Ya no se puede modificar; solo puedes revisarlo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else AquaCard(contentPadding = PaddingValues(14.dp), espacio = 8.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Avance de la revisión", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        Text("$completos de $total puntos", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(
                        progress = { avance },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        "$verificacionesListas/${state.items.size} comprobaciones · $evidenciasListas/${SlotEvidencia.entries.size} fotos generales",
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (registro != null && !state.cargando && completos < total) {
                        TextButton(onClick = {
                            val siguiente = vm.erroresChecklist(borradores).firstOrNull()
                            val foto = SlotEvidencia.entries.firstOrNull { fotoDe(registro, it).isBlank() }
                            irAPendiente(siguiente, foto)
                        }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Ir al siguiente pendiente") }
                    }
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).widthIn(max = 640.dp).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filas, key = { it.clave }) {
                    fila ->
                    when (fila) {
                        is Fila.Seccion -> AquaCard(onClick={
                            abiertas=ArrayList(if(fila.clave_ in abiertas) abiertas.filter { it!=fila.clave_ } else abiertas+fila.clave_)
                            }, fondo = MaterialTheme.colorScheme.surface, contentPadding = PaddingValues(14.dp)) {
                            val hechos = if (fila.clave_ == "evidencia") evidenciasListas else fila.completos
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(fila.titulo, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    Text("$hechos de ${fila.total} completados", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(if (fila.clave_ in abiertas) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (fila.clave_ in abiertas) "Cerrar sección" else "Abrir sección", tint = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(progress = { if (fila.total == 0) 0f else hechos.toFloat() / fila.total }, modifier = Modifier.fillMaxWidth())
                        }
                        is Fila.Punto -> {
                            val grupo = fila.grupo
                            val listos = grupo.items.count { Reglas.erroresItem(it).isEmpty() }
                            val conError = intentoContinuar && listos < grupo.items.size
                            AquaCard(
                                borde = if (conError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
                                espacio = 10.dp
                            ) {
                                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.size(28.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                                        Text(fila.numero.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text(grupo.nombre.removeSuffix(" (evidencia)"), style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                                    Text(if (grupo.personal) "$listos/${grupo.items.size} participantes revisados" else if (listos == grupo.items.size) "Completo" else "Pendiente",
                                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (grupo.critico) {
                                        val fallo = grupo.items.any { it.critico && it.estado == EstadoItem.NO_CUMPLE }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(14.dp),
                                                tint = if (fallo) Rojo else MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(if (fallo) "Incumplimiento crítico" else "Control crítico", style = MaterialTheme.typography.labelSmall,
                                                color = if (fallo) Rojo else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                grupo.items.forEachIndexed { indice, item ->
                                    key(item.id) {
                                        if (indice > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        val errores = if (intentoContinuar) Reglas.erroresItem(item.copy(observacion = borradores[item.id] ?: item.observacion)) else emptyList()
                                        val titulo = item.participanteId?.let { pid ->
                                            participantesPorId[pid]?.let { "${it.nombre} · ${it.funcion.etiqueta}" } ?: "Participante #$pid"
                                        }
                                        ChecklistCamposCompactos(
                                            item = item,
                                            tituloParticipante = titulo,
                                            errores = errores,
                                            focoObservacion = focos.getOrPut(item.id) { FocusRequester() },
                                            onEstado = { vm.cambiarEstado(item.id, it) },
                                            onObservacion = { borradores[item.id] = it; vm.cambiarObservacion(item.id, it) },
                                            onAdjuntar = { destino = "item:${item.id}"; abrirCamara() },
                                            habilitado = !bloqueado
                                        )
                                    }
                                }
                            }
                        }
                        is Fila.Evidencia -> {
                            val foto = registro?.let { fotoDe(it, fila.slot) }.orEmpty()
                            EvidenciaCard(
                                titulo = fila.slot.etiqueta,
                                descripcion = fila.slot.descripcion,
                                fotoUri = foto,
                                error = intentoContinuar && foto.isBlank(),
                                onTomar = {
                                destino = "slot:${fila.slot.name}"
                                abrirCamara()
                                },
                                habilitado = !bloqueado
                            )
                        }
                    }
                }
            }
            PieAcciones {
                BotonPrimario(
                    "Continuar con la salud de los buzos",
                    onClick = { continuar() },
                    icono = Icons.AutoMirrored.Filled.ArrowForward,
                    habilitado = registro != null && !state.cargando && (bloqueado || state.items.isNotEmpty()),
                    modifier = Modifier.widthIn(max = 608.dp).align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}
