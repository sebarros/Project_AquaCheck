package cl.aquacheck.ui.screens

// ARCHIVO: Checklist TPR-24 en grilla de 2 columnas, con foto obligatoria por ítem y validación guiada.

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.ChecklistItemCard
import cl.aquacheck.ui.components.FlujoAqua
import cl.aquacheck.ui.components.Seccion
import cl.aquacheck.util.Almacenamiento
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.PreChequeoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/** Fila de la grilla: título de categoría (ocupa las 2 columnas) o un punto a revisar (1 columna). */
private sealed interface Fila {
    val clave: String

    data class Categoria(val nombre: String) : Fila {
        override val clave get() = "cat_$nombre"
    }

    data class Punto(val item: ItemChequeo) : Fila {
        override val clave get() = "item_${item.id}"
    }
}

private fun armarFilas(items: List<ItemChequeo>): List<Fila> = buildList {
    var actual = ""
    items.forEach { item ->
        if (item.categoria != actual) {
            actual = item.categoria
            add(Fila.Categoria(actual))
        }
        add(Fila.Punto(item))
    }
}

@Composable
fun ChecklistScreen(id: Long, onVolver: () -> Unit, onContinuar: () -> Unit, vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val gridState = rememberLazyGridState()

    // Lo que el usuario está escribiendo (puede ir unos milisegundos por delante de la base de datos)
    val borradores = remember { mutableStateMapOf<Long, String>() }
    val focos = remember { mutableMapOf<Long, FocusRequester>() }
    var intentoContinuar by rememberSaveable { mutableStateOf(false) }

    // Adjuntar foto
    var itemActivo by rememberSaveable { mutableStateOf<Long?>(null) }
    var rutaCamara by rememberSaveable { mutableStateOf<String?>(null) }
    var elegirOrigen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.mensaje) {
        state.mensaje?.let { vm.consumirMensaje(); snackbar.showSnackbar(it) }
    }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tomada ->
        val item = itemActivo
        val ruta = rutaCamara
        rutaCamara = null
        if (tomada && item != null && ruta != null) vm.guardarFotoCamara(item, File(ruta))
        else if (ruta != null) File(ruta).delete()
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        val item = itemActivo
        if (uri != null && item != null) vm.importarFoto(item, uri)
    }

    fun abrirCamara() {
        elegirOrigen = false
        val archivo = Almacenamiento.nuevoArchivo(context)
        rutaCamara = archivo.absolutePath
        runCatching { camara.launch(Almacenamiento.uriParaCamara(context, archivo)) }
            .onFailure { rutaCamara = null; vm.mostrarMensaje("No se pudo abrir la cámara") }
    }

    fun abrirGaleria() {
        elegirOrigen = false
        runCatching { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            .onFailure { vm.mostrarMensaje("No se pudo abrir la galería") }
    }

    val filas = remember(state.items) { armarFilas(state.items) }
    val completos = state.items.count { Reglas.erroresItem(it).isEmpty() }
    val total = state.items.size
    val avance by animateFloatAsState(if (total == 0) 0f else completos / total.toFloat(), label = "avance")

    /** Valida con las reglas centralizadas; si algo falta, lleva al usuario al primer campo incompleto. */
    fun continuar() {
        intentoContinuar = true
        val errores = vm.erroresChecklist(borradores)
        val primero = errores.firstOrNull()
        if (primero == null) {
            onContinuar()
            return
        }
        val pendientes = errores.map { it.itemId }.distinct().size
        scope.launch {
            snackbar.showSnackbar("Faltan datos en $pendientes ítem(s). Te llevamos a «${primero.nombre}».")
        }
        scope.launch {
            val posicion = filas.indexOfFirst { it is Fila.Punto && it.item.id == primero.itemId }
            if (posicion >= 0) gridState.animateScrollToItem(posicion)
            if (primero.campo == Reglas.CampoItem.OBSERVACION) {
                delay(150)
                runCatching { focos[primero.itemId]?.requestFocus() }
            }
        }
    }

    Scaffold(
        topBar = { AquaTopBar("Checklist TPR-24", onVolver) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.padding(padding).imePadding()) {
            FlujoAqua(2, 4, "Verificación de condiciones de seguridad")
            Column(Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                Seccion("Revisión de seguridad", "$completos de $total ítems completos · cada ítem requiere una foto")
                LinearProgressIndicator(
                    progress = { avance },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    filas,
                    key = { it.clave },
                    span = { fila -> if (fila is Fila.Categoria) GridItemSpan(maxLineSpan) else GridItemSpan(1) }
                ) { fila ->
                    when (fila) {
                        is Fila.Categoria -> Text(
                            fila.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        is Fila.Punto -> {
                            val item = fila.item
                            val errores = if (intentoContinuar) {
                                Reglas.erroresItem(item.copy(observacion = borradores[item.id] ?: item.observacion))
                            } else emptyList()
                            ChecklistItemCard(
                                item = item,
                                errores = errores,
                                focoObservacion = focos.getOrPut(item.id) { FocusRequester() },
                                onEstado = { vm.cambiarEstado(item.id, it) },
                                onObservacion = {
                                    borradores[item.id] = it
                                    vm.cambiarObservacion(item.id, it)
                                },
                                onAdjuntar = {
                                    itemActivo = item.id
                                    elegirOrigen = true
                                }
                            )
                        }
                    }
                }
            }
            Button(
                onClick = { continuar() },
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) { Text("Continuar con salud del buzo") }
        }
    }

    if (elegirOrigen) {
        AlertDialog(
            onDismissRequest = { elegirOrigen = false },
            title = { Text("Adjuntar foto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { abrirCamara() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.AddAPhoto, null)
                        Text("  Tomar foto")
                    }
                    OutlinedButton(onClick = { abrirGaleria() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.PhotoLibrary, null)
                        Text("  Elegir de la galería")
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { elegirOrigen = false }) { Text("Cancelar") } }
        )
    }
}
