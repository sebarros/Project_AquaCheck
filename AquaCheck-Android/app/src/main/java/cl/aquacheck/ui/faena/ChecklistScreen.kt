package cl.aquacheck.ui.faena

// ARCHIVO: Paso 3: checklist TPR-24 (una columna) por buzo y común, con evidencias; la cámara es la única fuente de fotos.

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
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
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.model.Participante
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.model.SlotEvidencia
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.ChecklistItemCard
import cl.aquacheck.ui.components.EvidenciaCard
import cl.aquacheck.ui.components.PasosFaena
import cl.aquacheck.ui.components.rememberCamara
import cl.aquacheck.util.ModoPresentacion
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/** Fila de la lista: título de sección, un punto a revisar o una evidencia general. */
private sealed interface Fila {
    val clave: String

    data class Seccion(val clave_: String, val titulo: String, val completos: Int, val total: Int) : Fila {
        override val clave get() = "sec_$clave_"
    }

    data class Punto(val item: ItemChequeo, val numero: Int) : Fila {
        override val clave get() = "item_${item.id}"
    }

    data class Evidencia(val slot: SlotEvidencia) : Fila {
        override val clave get() = "evid_${slot.name}"
    }
}

/**
* Los ítems llegan ordenados: primero los de cada buzo y luego los comunes. Se abre una sección nueva cada vez
* que cambia el buzo o la categoría; las evidencias generales van al final.
*/
private fun armarFilas(items: List<ItemChequeo>, participantes: List<Participante>): List<Fila> = buildList {
    val porId = participantes.associateBy { it.id }
    var actual: Pair<Long?, String>? = null
    items.groupBy { it.participanteId to it.categoria }.values.flatten().forEachIndexed {
        indice, item ->
        val clave = item.participanteId to item.categoria
        if (clave != actual) {
            actual = clave
            val delGrupo = items.filter {
                it.participanteId == item.participanteId && it.categoria == item.categoria
            }
            val titulo = item.participanteId?.let {
                id ->
                porId[id]?.let { "${it.funcion.etiqueta} · ${it.nombre}" }
            } ?: item.categoria
            add(Fila.Seccion("${item.participanteId}_${item.categoria}", titulo, delGrupo.count { Reglas.erroresItem(it).isEmpty() }, delGrupo.size))
        }
        add(Fila.Punto(item, indice + 1))
    }
    add(Fila.Seccion("evidencia", "Evidencia fotográfica general", 0, SlotEvidencia.entries.size))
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

    // Lo que el usuario está escribiendo (puede ir unos milisegundos por delante de la base de datos)
    val borradores = remember { mutableStateMapOf<Long, String>() }
    val focos = remember { mutableMapOf<Long, FocusRequester>() }
    var intentoContinuar by rememberSaveable { mutableStateOf(false) }

    // Destino de la próxima foto: "item:{id}" o "slot:{NOMBRE}" (se guarda para sobrevivir a la cámara)
    var destino by rememberSaveable { mutableStateOf<String?>(null) }

    // Se muestra primero y se limpia después: si se limpiara antes, el cambio de clave cancelaría
    // este bloque y el aviso desaparecería al instante.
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

    // Hasta que carguen los datos la lista va vacía: si se armara solo con las evidencias, Compose conservaría
    // esa posición (por clave) al llegar los ítems y la pantalla abriría al final en vez de en el primero.
    val todasFilas = remember(state.items, state.participantes, state.cargando) {
        if (state.cargando) emptyList() else armarFilas(state.items, state.participantes)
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
    // Una vez registrado (al avanzar a la salud de los buzos) el checklist queda de solo lectura
    val bloqueado = registro?.let { it.cerrado || it.checklistConfirmado } == true
    fun fotoDe(r: PreChequeo, slot: SlotEvidencia) = when (slot) {
        SlotEvidencia.EQUIPO -> r.fotoEquipo
        SlotEvidencia.BUZOS -> r.fotoBuzos
        SlotEvidencia.CHECK -> r.fotoCheck
    }
    val evidenciasListas = registro?.let {
        r -> SlotEvidencia.entries.count { fotoDe(r, it).isNotBlank() }
    } ?: 0
    val completos = state.items.count { Reglas.erroresItem(it).isEmpty() } + evidenciasListas
    val total = state.items.size + SlotEvidencia.entries.size
    val avance by animateFloatAsState(if (total == 0) 0f else completos / total.toFloat(), label = "avance")

    /** Valida con las reglas centralizadas; si algo falta, lleva al usuario al primer campo incompleto. */
    fun continuar() {
        val actual = registro ?: return
        if (bloqueado) {
            onContinuar()
            return
        }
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
                "Faltan datos en ${errores.map { it.itemId }.distinct().size} ítem(s). Te llevamos a «${primero.nombre}»."
            } else "Falta la evidencia fotográfica general."
            snackbar.showSnackbar(texto)
        }
        scope.launch {
            val grupo = if(primero != null) state.items.firstOrNull { it.id==primero.itemId }?.let { "${it.participanteId}_${it.categoria}" } else "evidencia"
            if(grupo != null && grupo !in abiertas) abiertas=ArrayList(abiertas+grupo)
            delay(150)
            var g="";
            val visibles=todasFilas.filter {
                f -> if(f is Fila.Seccion) { g=f.clave_;
                    true } else g in abiertas
            }
            val posicion = if (primero != null) visibles.indexOfFirst { it is Fila.Punto && it.item.id == primero.itemId }
            else visibles.indexOfFirst { it is Fila.Evidencia && it.slot == faltantes.first() }
            if (posicion >= 0) listState.animateScrollToItem(posicion)
            if (primero?.campo == Reglas.CampoItem.OBSERVACION) {
                delay(150)
                runCatching { focos[primero.itemId]?.requestFocus() }
            }
        }
    }

    Scaffold(
        topBar = {
        AquaTopBar("Checklist TPR-24", onVolver, acciones = {
            // Solo para la presentación: avanza sin completar ni fotografiar nada (ver ModoPresentacion)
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
        Column(Modifier.padding(padding).imePadding()) {
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                } else AquaCard(contentPadding = PaddingValues(10.dp), espacio = 8.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Avance de la revisión", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        Text("$completos de $total", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(
                        progress = { avance },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        "Revisa todos los elementos de cada grupo. Adjunta fotos en puntos críticos y hallazgos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filas, key = { it.clave }) {
                    fila ->
                    when (fila) {
                        is Fila.Seccion -> AquaCard(onClick={
                            abiertas=ArrayList(if(fila.clave_ in abiertas) abiertas.filter { it!=fila.clave_ } else abiertas+fila.clave_)
                            }) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    fila.titulo.uppercase(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (fila.clave_ != "evidencia") {
                                    Text("${fila.completos}/${fila.total}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(if(fila.clave_ in abiertas) "  −" else "  +", color=MaterialTheme.colorScheme.primary)
                            }
                        }
                        is Fila.Punto -> {
                            val item = fila.item
                            val errores = if (intentoContinuar) {
                                Reglas.erroresItem(item.copy(observacion = borradores[item.id] ?: item.observacion))
                            } else emptyList()
                            ChecklistItemCard(
                                numero = fila.numero,
                                item = item,
                                errores = errores,
                                focoObservacion = focos.getOrPut(item.id) { FocusRequester() },
                                onEstado = { vm.cambiarEstado(item.id, it) },
                                onObservacion = {
                                borradores[item.id] = it
                                vm.cambiarObservacion(item.id, it)
                                },
                                onAdjuntar = {
                                destino = "item:${item.id}"
                                abrirCamara()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                habilitado = !bloqueado
                            )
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
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BotonPrimario(
                "Continuar con la salud de los buzos",
                onClick = { continuar() },
                icono = Icons.AutoMirrored.Filled.ArrowForward,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
