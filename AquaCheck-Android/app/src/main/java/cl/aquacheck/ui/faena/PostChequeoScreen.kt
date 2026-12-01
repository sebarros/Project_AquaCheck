package cl.aquacheck.ui.faena

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.aquacheck.data.remote.BitacoraRemota
import cl.aquacheck.model.FuncionBuzo
import cl.aquacheck.ui.components.*
import cl.aquacheck.util.PlanInmersion
import cl.aquacheck.util.Reglas
import cl.aquacheck.util.Exportador
import cl.aquacheck.viewmodel.PreChequeoViewModel

@Composable
fun PostChequeoScreen(id: Long, onVolver: () -> Unit, onGuardado: () -> Unit, vm: PreChequeoViewModel = viewModel()) {
    LaunchedEffect(id) { vm.cargar(id) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val registro = state.registro
    val context = androidx.compose.ui.platform.LocalContext.current
    val campos = rememberSaveable(id, saver = mapSaver(
        save = { mapa: SnapshotStateMap<String, String> -> mapa.toMap() },
        restore = { guardado -> mutableStateMapOf<String,String>().apply { guardado.forEach { (k,v) -> put(k,v as String) } } }
    )) { mutableStateMapOf<String, String>() }
    var observacion by rememberSaveable(id) { mutableStateOf("") }
    var error by rememberSaveable(id) { mutableStateOf("") }
    var confirmar by remember { mutableStateOf(false) }
    var abierto by rememberSaveable(id) { mutableStateOf<Long?>(null) }
    var etapas by rememberSaveable(id) { mutableStateOf(false) }
    fun clave(pid: Long, n: Int, campo: String) = "$pid:$n:$campo"
    fun valor(pid: Long, n: Int, campo: String) = campos[clave(pid,n,campo)].orEmpty()
    fun cantidad(pid: Long) = valor(pid,0,"cantidad").toIntOrNull() ?: 1
    fun participacion(pid: Long, asistente: Boolean) = if (asistente) "No" else valor(pid,0,"inmersion")
    fun construir(): Map<Long,List<BitacoraRemota>>? {
        val salida = linkedMapOf<Long,List<BitacoraRemota>>()
        for (p in state.participantes) {
            val hizo = participacion(p.id, p.funcion == FuncionBuzo.ASISTENTE)
            if (hizo.isBlank()) { abierto = p.id; error = "Indica si ${p.nombre} realizó inmersión"; return null }
            if (hizo == "No") {
                salida[p.id] = listOf(BitacoraRemota(p.buzoId,null,null,null,null,"No realizó inmersión",valor(p.id,0,"obs"),"MANUAL",numero=0))
                continue
            }
            val registros = mutableListOf<BitacoraRemota>()
            for (n in 1..cantidad(p.id)) {
                fun v(k: String) = valor(p.id,n,k)
                val condicion = v("condicion")
                val err = Reglas.validarPostBuzo(p.funcion, condicion, v("sat"), v("prof"), v("tiempo"), v("desc"), v("asc"), true)
                if (condicion !in Reglas.CONDICIONES_POST.filter { it != "No realizó inmersión" } || err.isNotEmpty()) { abierto = p.id; error = "Revisa ${p.nombre}, inmersión $n: ${err.values.firstOrNull() ?: "selecciona la condición"}"; return null }
                if (condicion != "Sin novedad" && v("obs").trim().length < 5) { abierto = p.id; error = "Describe la novedad de ${p.nombre}, inmersión $n"; return null }
                val intervalo = v("intervalo").toIntOrNull()
                if ((n>1 || v("intervalo").isNotBlank()) && (intervalo == null || intervalo !in 0..10080)) { abierto = p.id; error = "Registra el intervalo de superficie de ${p.nombre}, inmersión $n"; return null }
                registros += BitacoraRemota(p.buzoId,v("prof").toInt(),v("tiempo").toInt(),v("desc").toInt(),v("asc").toInt(),condicion,v("obs").trim(),"MANUAL",v("sat").toIntOrNull(),n,intervalo)
            }
            salida[p.id] = registros
        }
        error = ""
        return salida.takeIf { it.isNotEmpty() }
    }
    Scaffold(topBar = { AquaTopBar("Cierre de la faena", onVolver) }) { padding ->
        PantallaFormulario(padding, acciones = {
            BotonPrimario("Guardar cierre", onClick = { if (construir() != null) confirmar = true }, cargando = state.exportando, habilitado = registro?.cerrado == true && registro.syncEstado == "SINCRONIZADO" && !registro.postCompletado && !state.cargando && !state.exportando)
        }) {
            AquaCard(fondo = MaterialTheme.colorScheme.primaryContainer, espacio = 10.dp) {
                Text("Bitácora de cierre", style = MaterialTheme.typography.headlineSmall)
                Text(registro?.centro.orEmpty(), style = MaterialTheme.typography.titleMedium)
                DatoFila("Plan registrado", "${registro?.profundidad ?: 0} m · ${registro?.tiempoPrevisto ?: 0} min")
                Text("Registra lo que ocurrió. Las desviaciones generan alertas, no impiden guardar la bitácora.", style = MaterialTheme.typography.bodySmall)
            }
            if (registro?.cerrado == true && !registro.postCompletado && registro.confirmacionesAst in listOf("EQUIPO_CONFIRMADO_V5", "EQUIPO_CONFIRMADO_V6") && registro.faseOperacion != "POST_PENDIENTE") {
                AquaCard {
                    TextButton(onClick = { etapas = !etapas }) { Text(if (etapas) "Ocultar etapas operativas" else "Etapas operativas · consultar") }
                    if (etapas) {
                        Text("Registra cada etapa únicamente cuando ocurra. No registres un inicio retroactivo para evitar una alerta.", style = MaterialTheme.typography.bodySmall)
                        if (registro.faseOperacion == "EN_EJECUCION") BotonSecundario("Registrar fin de operación", onClick = { vm.cambiarFaseOperacion(false) }, habilitado = !state.exportando)
                        else BotonSecundario("Registrar inicio de operación", onClick = { vm.cambiarFaseOperacion(true) }, habilitado = !state.exportando)
                        Text("Si ya terminó la operación sin registrar sus etapas, guarda los datos reales; se notificará la falta de trazabilidad.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text("Participantes", style = MaterialTheme.typography.titleLarge)
            state.participantes.forEach { p ->
                val asistente = p.funcion == FuncionBuzo.ASISTENTE
                val hizo = participacion(p.id, asistente)
                AquaCard(espacio = 8.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.nombre, style = MaterialTheme.typography.titleMedium)
                            Text(p.funcion.etiqueta + " · " + if (hizo == "Sí") "Inmersión" else if (hizo == "No") "Superficie" else "Por registrar", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { abierto = if (abierto == p.id) null else p.id }) {
                            Icon(if (abierto == p.id) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, "Abrir registro de ${p.nombre}")
                        }
                    }
                    if (abierto == p.id) {
                    if (!asistente) Selector("¿Realizó inmersión?", listOf("Sí", "No"), hizo, { campos[clave(p.id,0,"inmersion")] = it })
                    if (hizo == "No") CampoTexto(valor(p.id,0,"obs"), { campos[clave(p.id,0,"obs")] = it.take(300) }, "Observación opcional", lineas = 2)
                    if (hizo == "Sí") {
                        for (n in 1..cantidad(p.id)) {
                            fun v(k: String) = valor(p.id,n,k)
                            fun set(k: String, value: String) { campos[clave(p.id,n,k)] = value }
                            HorizontalDivider()
                            Text("Inmersión $n", style = MaterialTheme.typography.titleSmall)
                            Selector("Condición posterior", Reglas.CONDICIONES_POST.filter { it != "No realizó inmersión" }, v("condicion"), { set("condicion",it) })
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CampoTexto(v("prof"), { set("prof",it.filter(Char::isDigit).take(3)) }, "Profundidad", Modifier.weight(1f), teclado=KeyboardType.Number,sufijo="m",etiquetaCompacta=true)
                                CampoTexto(v("tiempo"), { set("tiempo",it.filter(Char::isDigit).take(3)) }, "Tiempo de fondo", Modifier.weight(1f), teclado=KeyboardType.Number,sufijo="min",etiquetaCompacta=true)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CampoTexto(v("desc"), { set("desc",it.filter(Char::isDigit).take(3)) }, "Descenso", Modifier.weight(1f), teclado=KeyboardType.Number,sufijo="m/min",etiquetaCompacta=true)
                                CampoTexto(v("asc"), { set("asc",it.filter(Char::isDigit).take(3)) }, "Ascenso", Modifier.weight(1f), teclado=KeyboardType.Number,sufijo="m/min",etiquetaCompacta=true)
                            }
                            CampoTexto(v("intervalo"), { set("intervalo",it.filter(Char::isDigit).take(5)) }, if(n>1) "Intervalo en superficie" else "Intervalo previo (si hubo otra inmersión)", teclado=KeyboardType.Number,sufijo="min")
                            CampoTexto(v("sat"), { set("sat",it.filter(Char::isDigit).take(3)) }, "Saturación final (opcional)", teclado=KeyboardType.Number,sufijo="%")
                            CampoTexto(v("obs"), { set("obs",it.take(300)) }, "Observación", lineas=2)
                            val avisos = PlanInmersion.desviaciones(v("prof").toIntOrNull(), v("tiempo").toIntOrNull(), registro?.tablaReferencia.orEmpty(), registro?.profundidad ?: 0, registro?.tiempoPrevisto ?: 0, v("desc").toIntOrNull(), v("asc").toIntOrNull(), n>1 || v("intervalo").isNotBlank())
                            avisos.forEach { Text(it, color=MaterialTheme.colorScheme.error, style=MaterialTheme.typography.bodySmall) }
                        }
                        Row {
                            TextButton(onClick = { campos[clave(p.id,0,"cantidad")] = (cantidad(p.id)+1).toString() }, enabled=cantidad(p.id)<20) { Text("+ Agregar inmersión") }
                            if(cantidad(p.id)>1) TextButton(onClick = { val n=cantidad(p.id); campos.keys.filter { it.startsWith("${p.id}:$n:") }.toList().forEach { campos.remove(it) }; campos[clave(p.id,0,"cantidad")] = (n-1).toString() }) { Text("Quitar última") }
                        }
                    }
                    }
                }
            }
            AquaCard {
                Text("Observación del supervisor", style = MaterialTheme.typography.titleMedium)
                CampoTexto(observacion, { observacion=it.take(1000) }, "Observación opcional", lineas=3)
            }
            if (error.isNotBlank()) Text(error, color=MaterialTheme.colorScheme.error)
            state.mensaje?.let { Text(it, color=MaterialTheme.colorScheme.error) }
        }
    }
    if (confirmar) DialogoConfirmar("Registrar cierre", "Se guardarán las inmersiones reales y las desviaciones para revisión. El servidor generará el informe final al sincronizar.", onConfirmar = {
        confirmar=false
        construir()?.let { datos -> vm.guardarPostMultiple(datos, observacion) { archivo ->
            if (archivo != null) Exportador.enviarPorCorreo(context, archivo, "AquaCheck · Post-chequeo", "Informe local de cierre. El informe del servidor se genera al sincronizar.")
            onGuardado()
        } }
    }, onCancelar={ confirmar=false })
}
