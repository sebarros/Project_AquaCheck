package cl.aquacheck.ui.buzos

// ARCHIVO: Ficha de un buzo (nueva o existente) con validación de los campos obligatorios.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.model.CategoriaBuzo
import cl.aquacheck.ui.components.PantallaFormulario
import cl.aquacheck.ui.components.AquaCard
import cl.aquacheck.ui.components.AquaTopBar
import cl.aquacheck.ui.components.BotonPrimario
import cl.aquacheck.ui.components.CampoTexto
import cl.aquacheck.ui.components.Selector
import cl.aquacheck.util.Catalogos
import cl.aquacheck.util.Reglas
import cl.aquacheck.viewmodel.BuzosViewModel

@Composable
fun BuzoFormScreen(id: Long, onVolver: () -> Unit, onGuardado: () -> Unit, vm: BuzosViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var nombre by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf(CategoriaBuzo.INTERMEDIO.etiqueta) }
    var empresa by rememberSaveable { mutableStateOf("") }
    var imc by rememberSaveable { mutableStateOf("") }
    var edad by rememberSaveable { mutableStateOf("") }
    var nota by rememberSaveable { mutableStateOf("") }
    var examen by rememberSaveable { mutableStateOf(true) }
    var test by rememberSaveable { mutableStateOf(false) }
    var restriccion by rememberSaveable { mutableStateOf("") }
    var cargado by rememberSaveable { mutableStateOf(false) }
    var intento by rememberSaveable { mutableStateOf(false) }

    // Se limpian los errores de otra pantalla al entrar y se precarga la ficha existente una sola vez
    DisposableEffect(Unit) {
        vm.limpiarErrores()
        onDispose { }
    }
    LaunchedEffect(state.buzos) {
        if (!cargado && id != 0L) {
            state.buzos.firstOrNull { it.id == id }?.let {
                b ->
                cargado = true
                nombre = b.nombre
                categoria = b.categoria.etiqueta
                empresa = b.empresa
                edad = b.edad.toString()
                imc = b.imc?.toString().orEmpty()
                nota = b.notaEscuela?.toString().orEmpty()
                examen = b.examenVigente
                test = b.testEsfuerzo
                restriccion = b.restriccion
            }
        }
    }

    val errores = if (intento) state.errores else emptyMap()
    val edadNumero = edad.toIntOrNull()

    Scaffold(topBar = {
        AquaTopBar(if (id == 0L) "Nuevo buzo" else "Ficha del buzo", onVolver)
        }) {
        padding ->
        PantallaFormulario(padding, acciones = {
            BotonPrimario(
                "Guardar ficha",
                onClick = {
                intento = true
                val cat = CategoriaBuzo.entries.first { it.etiqueta == categoria }
                vm.guardar(id, nombre, cat, empresa, edad, nota, examen, test, restriccion, imc, onGuardado)
                },
                icono = Icons.Default.Check
            )
            }) {
            AquaCard(espacio = 8.dp) {
                Text("Datos personales", style = MaterialTheme.typography.titleMedium)
                CampoTexto(nombre, { nombre = it.take(60) }, "Nombre completo", error = errores["nombre"],
                    icono = Icons.Outlined.Person, imeAction = ImeAction.Next)
                Selector("Empresa de buceo", Catalogos.empresasBuceo, empresa, { empresa = it }, errores["empresa"],
                    Icons.Outlined.Business)
                CampoTexto(
                    edad, { edad = it.filter(Char::isDigit).take(2) }, "Edad", error = errores["edad"],
                    teclado = KeyboardType.Number, icono = Icons.Outlined.Cake, sufijo = "años", imeAction = ImeAction.Next
                )
            }

            AquaCard(espacio = 8.dp) {
                Text("Habilitación", style = MaterialTheme.typography.titleMedium)
                Selector("Matrícula de buceo", CategoriaBuzo.entries.map { it.etiqueta }, categoria, { categoria = it },
                    icono = Icons.Outlined.Category)
                CampoTexto(
                    nota, { nota = it.filter(Char::isDigit).take(3) }, "Evaluación de la escuela de buceo",
                    error = errores["nota"],
                    teclado = KeyboardType.Number, icono = Icons.Outlined.School, sufijo = "%", imeAction = ImeAction.Next
                )
                CampoTexto(imc, { imc = it.take(6) }, "IMC", error = errores["imc"], teclado = KeyboardType.Decimal)
                errores["servidor"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Fila("Examen preocupacional vigente", examen) { examen = it }
                if (edadNumero != null && edadNumero > Reglas.EDAD_TEST_ESFUERZO) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Fila("Test de esfuerzo al día (mayores de ${Reglas.EDAD_TEST_ESFUERZO} años)", test) { test = it }
                }
                CampoTexto(
                    restriccion, { restriccion = it.take(100) }, "Restricción vigente (opcional)",
                    ayuda = "Déjalo vacío si el buzo no tiene restricciones.", lineas = 2
                )
            }


        }
    }
}

@Composable
private fun Fila(texto: String, valor: Boolean, onCambio: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = valor, onCheckedChange = onCambio)
    }
}
