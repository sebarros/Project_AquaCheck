package cl.aquacheck.ui.historial

// ARCHIVO: Historial de faenas: búsqueda por texto y filtros por estado o resultado.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import cl.aquacheck.ui.components.EstadoHistorial
import cl.aquacheck.ui.revision.FaenaEnLineaCard
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.EstadoVacio
import cl.aquacheck.ui.components.RegistroCard
import cl.aquacheck.ui.theme.AzulSuave
import cl.aquacheck.viewmodel.FiltroHistorial
import cl.aquacheck.viewmodel.HistorialViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(onVolver: () -> Unit, onDetalle: (Long) -> Unit, onRemota: (String) -> Unit = {},
    vm: HistorialViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val teclado = LocalSoftwareKeyboardController.current
    val visibles = state.visibles
    val remotas = state.remotasVisibles
    val total = visibles.size + remotas.size
    LaunchedEffect(vm) {
        while (true) {
            vm.actualizar();
            delay(45000)
        }
    }

    Scaffold(
        topBar = {
        AquaTopBar("Historial de faenas", onVolver, acciones = {
            IconButton(onClick = vm::actualizar, enabled = !state.cargando) { Icon(Icons.Default.Refresh,
                    "Actualizar historial") }
            })
        }
    ) {
        padding ->
        Column(Modifier.padding(padding)) {
            // Búsqueda y filtros (fijos arriba; solo la lista se desplaza)
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.busqueda,
                    onValueChange = vm::buscar,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Buscar por centro, buzo, supervisor o fecha") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                    if (state.busqueda.isNotEmpty()) IconButton(onClick = { vm.buscar("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Borrar búsqueda")
                    }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { teclado?.hide() }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FiltroHistorial.entries, key = { it.name }) {
                        filtro ->
                        FilterChip(
                            selected = state.filtro == filtro,
                            onClick = { vm.filtrar(filtro) },
                            label = {
                            Text("${filtro.etiqueta} · ${state.cantidad(filtro)}")
                            },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White,
                                selectedContainerColor = AzulSuave,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
                Text(
                    if (total == 1) "1 resultado" else "$total resultados",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            EstadoHistorial(state.actualizado, state.desdeCache, state.cargando)
            state.error?.let {
                Text(it, modifier = Modifier.padding(horizontal = 18.dp), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error)
            }
            PullToRefreshBox(isRefreshing = state.cargando, onRefresh = vm::actualizar, modifier = Modifier.weight(1f)) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (total == 0) {
                        item {
                            EstadoVacio(
                                Icons.Outlined.SearchOff,
                                if (state.cantidad(FiltroHistorial.TODOS) == 0) "Todavía no hay registros" else "Sin coincidencias",
                                if (state.cantidad(FiltroHistorial.TODOS) == 0) "Las faenas que se registren aparecerán aquí."
                                else "Prueba con otro texto o cambia el filtro seleccionado."
                            )
                        }
                    }
                    items(visibles, key = { "local:${it.id}" }) {
                        registro ->
                        val remoto = state.bandeja.faenas.firstOrNull { it.id == registro.remotoId }
                        Column {
                            RegistroCard(registro, onClick = { onDetalle(registro.id) })
                            if (remoto != null) androidx.compose.material3.TextButton(onClick = { onRemota(remoto.id) }) { Text("Ver versión del servidor") }
                        }
                    }
                    items(remotas, key = { "remota:${it.id}" }) {
                        f ->
                        Column {
                            FaenaEnLineaCard(f, "${state.centro(f)} · ${state.buzos(f)}") { onRemota(f.id) }
                            state.registros.firstOrNull { it.remotoId == f.id }?.let {
                                local ->
                                androidx.compose.material3.TextButton(onClick = { onDetalle(local.id) }) { Text("Ver copia local original") }
                            }
                        }
                    }
                }
            }
        }
    }
}
