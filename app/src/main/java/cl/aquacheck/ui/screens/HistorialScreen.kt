package cl.aquacheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.Resultado
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BarraInferior
import cl.aquacheck.ui.components.RegistroCard
import cl.aquacheck.ui.components.Seccion
import cl.aquacheck.viewmodel.HistorialViewModel

@Composable
fun HistorialScreen(onInicio: () -> Unit, onDetalle: (Long) -> Unit, vm: HistorialViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    Scaffold(topBar = { AquaTopBar("Historial de faenas") }, bottomBar = { BarraInferior(1, onInicio, {}) }) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 18.dp)) {
            Seccion("Registros almacenados", "Consulta por centro, buzo o fecha")
            OutlinedTextField(
                state.busqueda, vm::buscar, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), singleLine = true,
                label = { Text("Buscar") }, leadingIcon = { Icon(Icons.Default.Search, null) }
            )
            Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(state.filtro == null, { vm.filtrar(null) }, label = { Text("Todos") })
                Resultado.entries.forEach { r -> FilterChip(state.filtro == r, { vm.filtrar(r) }, label = { Text(r.etiqueta) }) }
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.visibles.isEmpty()) item { Text("No hay registros que coincidan con la búsqueda.") }
                items(state.visibles, key = { it.id }) { registro -> RegistroCard(registro) { onDetalle(registro.id) } }
            }
        }
    }
}
