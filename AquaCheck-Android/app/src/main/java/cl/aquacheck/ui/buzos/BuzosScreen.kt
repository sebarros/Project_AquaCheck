package cl.aquacheck.ui.buzos

// ARCHIVO: Registro de buzos: lista con búsqueda, filtros por categoría y habilitación, y acceso a la ficha.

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.CategoriaBuzo
import cl.aquacheck.model.Rol
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.EstadoVacio
import cl.aquacheck.ui.components.IconoCirculo
import cl.aquacheck.ui.components.Insignia
import cl.aquacheck.ui.theme.AzulSuave
import cl.aquacheck.ui.theme.Rojo
import cl.aquacheck.ui.theme.Verde
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.BuzosViewModel

@Composable
fun BuzosScreen(rol: Rol, onVolver: () -> Unit, onNuevo: () -> Unit, onEditar: (Long) -> Unit, vm: BuzosViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val visibles = state.visibles
    val puedeEditar = rol == Rol.ADMIN

    Scaffold(topBar = { AquaTopBar("Registro de buzos", onVolver) }) {
        padding ->
        Column(Modifier.padding(padding)) {
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.busqueda,
                    onValueChange = vm::buscar,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Buscar por nombre o empresa") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                    if (state.busqueda.isNotEmpty()) IconButton(onClick = { vm.buscar("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Borrar búsqueda")
                    }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Chip("Todos", state.categoria == null && !state.soloNoHabilitados) {
                            vm.filtrarCategoria(null)
                            vm.filtrarNoHabilitados(false)
                        }
                    }
                    items(CategoriaBuzo.entries, key = { it.name }) {
                        categoria ->
                        Chip(categoria.etiqueta, state.categoria == categoria) {
                            vm.filtrarCategoria(if (state.categoria == categoria) null else categoria)
                        }
                    }
                    item {
                        Chip("No habilitados", state.soloNoHabilitados) { vm.filtrarNoHabilitados(!state.soloNoHabilitados) }
                    }
                }
                Text(
                    if (visibles.size == 1) "1 buzo" else "${visibles.size} buzos",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (visibles.isEmpty()) {
                    item {
                        EstadoVacio(Icons.Outlined.Search, "Sin buzos", "No hay buzos que coincidan con la búsqueda o el filtro.")
                    }
                }
                items(visibles, key = { it.id }) {
                    buzo ->
                    val motivos = Reglas.motivosHabilitacion(buzo)
                    AquaCard(onClick = if (puedeEditar) ({ onEditar(buzo.id) }) else null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconoCirculo(Icons.Outlined.Person, if (motivos.isEmpty()) Verde else Rojo,
                                tamano = 44.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(buzo.nombre, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${buzo.categoria.etiqueta} · ${buzo.empresa}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (motivos.isEmpty()) Insignia("Habilitado", Verde) else Insignia("No habilitado",
                                    Rojo)
                            }
                            if (puedeEditar) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                                tint = MaterialTheme.colorScheme.outline)
                        }
                        if (motivos.isNotEmpty()) {
                            Text(
                                motivos.joinToString(" · ").replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodySmall,
                                color = Rojo
                            )
                        }
                    }
                }
            }
            if (puedeEditar) {
                BotonPrimario("Agregar buzo", onClick = onNuevo, icono = Icons.Default.Add, modifier = Modifier.padding(16.dp))
            }
        }
    }
}

@Composable
private fun Chip(texto: String, seleccionado: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = seleccionado,
        onClick = onClick,
        label = { Text(texto) },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.White,
            selectedContainerColor = AzulSuave,
            selectedLabelColor = MaterialTheme.colorScheme.primary
        )
    )
}
