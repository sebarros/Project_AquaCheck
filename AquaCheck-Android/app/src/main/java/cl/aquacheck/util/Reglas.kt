package cl.aquacheck.util

// ARCHIVO: Reglas de negocio y validaciones puras (fáciles de probar con tests unitarios).

import cl.aquacheck.model.Buzo
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.FuncionBuzo
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.model.NivelSalud
import cl.aquacheck.model.Participante
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.model.Resultado
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/**
* Reglas de negocio y validaciones. Son funciones puras (no dependen de Android),
* por eso se pueden probar con pruebas unitarias simples.
* Los umbrales de salud son parámetros preventivos internos: la aplicación informa el nivel y sus motivos,
* pero nunca muestra al usuario los rangos de los signos vitales.
*/
object Reglas {

    // Parámetros operacionales (un solo lugar para ajustarlos)
    const val NOTA_MINIMA_ESCUELA = 60       // % mínimo de la evaluación de la escuela de buceo
    const val EDAD_TEST_ESFUERZO = 45        // sobre esta edad se exige test de esfuerzo
    const val PROFUNDIDAD_MAX_OPERACION = 40 // profundidad máxima de las faenas de la empresa
    const val VEL_MAX_DESCENSO = 24          // m/min
    const val VEL_MAX_ASCENSO = 9            // m/min

    val FORMATO_FECHA: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT)
    private val FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm")

    /**
    * Fecha (dd-MM-aaaa) y hora (HH:mm) actuales del dispositivo, tomadas del mismo instante para que
    * no se desfasen si el reloj cruza la medianoche. Es el sello de tiempo automático del registro.
    */
    fun marcaTiempo(): Pair<String, String> {
        val ahora = LocalDateTime.now()
        return ahora.format(FORMATO_FECHA) to ahora.format(FORMATO_HORA)
    }

    /** El mensaje no revela el rango permitido: solo indica que el valor no es válido. */
    private fun rango(texto: String, min: Int, max: Int): String? {
        val n = texto.trim().toIntOrNull() ?: return "Ingresa un valor"
        return if (n in min..max) null else "Valor no válido, revísalo"
    }

    // region: buzos y faena
    /** Motivos por los que un buzo no puede participar (vacía = habilitado). [profundidad] valida su categoría. */
    fun motivosHabilitacion(b: Buzo, profundidad: Int? = null): List<String> = buildList {
        if (b.imc != null && (!b.imc.isFinite() || b.imc !in 18.5..30.0)) add("IMC fuera del rango configurado")
        if (!b.examenVigente) add("examen preocupacional vencido")
        if (b.edad > EDAD_TEST_ESFUERZO && !b.testEsfuerzo) add("falta el test de esfuerzo (mayores de $EDAD_TEST_ESFUERZO años)")
        val nota = b.notaEscuela
        if (nota == null) add("sin habilitación de la escuela de buceo")
        else if (nota < NOTA_MINIMA_ESCUELA) add("evaluación de la escuela bajo el mínimo")
        if (b.restriccion.isNotBlank()) add("restricción vigente: ${b.restriccion.trim()}")
        if (profundidad != null && profundidad > b.categoria.profundidadMax) {
            add("su categoría (${b.categoria.etiqueta}) no permite operar a esa profundidad")
        }
    }

    fun estaHabilitado(b: Buzo): Boolean = motivosHabilitacion(b).isEmpty()

    /** Validación de la ficha de un buzo. Claves: nombre, empresa, edad, nota. */
    fun validarBuzo(nombre: String, empresa: String, edad: String, nota: String): Map<String, String> {
        val errores = mutableMapOf<String, String>()
        if (nombre.trim().length < 5) errores["nombre"] = "Ingresa el nombre completo"
        if (empresa.isBlank()) errores["empresa"] = "Selecciona la empresa"
        val e = edad.trim().toIntOrNull()
        if (e == null) errores["edad"] = "Ingresa la edad" else if (e !in 18..70) errores["edad"] = "Edad no válida"
        val n = nota.trim().toIntOrNull()
        if (n == null) errores["nota"] = "Ingresa el porcentaje" else if (n !in 0..100) errores["nota"] = "Porcentaje no válido"
        return errores
    }

    /**
    * Validación de la nueva faena. Claves: centro, empresa, supervisorBuceo, profundidad, operativo, emergencia.
    * Cada faena exige un buzo operativo y otro de emergencia, ambos habilitados para la profundidad prevista.
    */
    fun validarFaena(
        centro: String, empresa: String, supervisorBuceo: String, profundidad: String,
        operativo: Buzo?, emergencia: Buzo?
    ): Map<String, String> {
        val errores = mutableMapOf<String, String>()
        if (centro.isBlank()) errores["centro"] = "Selecciona un centro"
        if (empresa.isBlank()) errores["empresa"] = "Selecciona la empresa de buceo"
        if (supervisorBuceo.trim().length < 5) errores["supervisorBuceo"] = "Ingresa el nombre del supervisor de buceo"
        val prof = profundidad.trim().toIntOrNull()
        if (prof == null) errores["profundidad"] = "Ingresa la profundidad prevista"
        else if (prof !in 1..PROFUNDIDAD_MAX_OPERACION) errores["profundidad"] = "Profundidad no válida para la operación"

        fun revisar(clave: String, buzo: Buzo?, falta: String) {
            if (buzo == null) {
                errores[clave] = falta
                return
            }
            val motivos = motivosHabilitacion(buzo, prof)
            if (motivos.isNotEmpty()) errores[clave] = "No habilitado: ${motivos.first()}"
        }
        revisar("operativo", operativo, "Selecciona el buzo operativo")
        revisar("emergencia", emergencia, "Selecciona el buzo de emergencia")
        if (operativo != null && emergencia != null && operativo.id == emergencia.id) {
            errores["emergencia"] = "Debe ser un buzo distinto del operativo"
        }
        return errores
    }
    // endregion

    // region: análisis seguro del trabajo (AST)
    const val MIN_PASOS_AST = 3
    const val MAX_PASOS_AST = 8

    /**
    * Validación del AST. Claves: tipo, pasos, paso_{i}_desc, paso_{i}_ctrl, entiende, permisos.
    * [pasos] es la lista de (descripción, medida de control).
    */
    fun validarAst(tipo: String, pasos: List<Pair<String, String>>, entiende: Boolean, permisos: Boolean): Map<String, String> {
        val errores = mutableMapOf<String, String>()
        if (tipo.isBlank()) errores["tipo"] = "Selecciona el tipo de faena"
        if (pasos.size < MIN_PASOS_AST) errores["pasos"] = "Planifica al menos $MIN_PASOS_AST pasos"
        pasos.forEachIndexed {
            i, (descripcion, control) ->
            if (descripcion.trim().length < 5) errores["paso_${i}_desc"] = "Describe el paso"
            if (control.trim().length < 5) errores["paso_${i}_ctrl"] = "Indica la medida de control"
        }
        if (!entiende) errores["entiende"] = "Confirma que el equipo entiende la tarea"
        if (!permisos) errores["permisos"] = "Confirma que se cuenta con los permisos necesarios"
        return errores
    }
    // endregion

    // region: salud
    /**
    * Validación de los signos vitales. La glicemia es opcional. Los mensajes no incluyen rangos.
    * Claves: temperatura, sistolica, diastolica, saturacion, pulso, glicemia.
    */
    fun validarSalud(
        sistolica: String, diastolica: String, saturacion: String, pulso: String,
        temperatura: String = "36.5", glicemia: String = ""
    ): Map<String, String> {
        val errores = mutableMapOf<String, String>()
        val t = temperatura.trim().replace(',', '.').toDoubleOrNull()
        if (t == null) errores["temperatura"] = "Ingresa un valor"
        else if (t < 33.0 || t > 43.0) errores["temperatura"] = "Valor no válido, revísalo"
        rango(sistolica, 70, 250)?.let { errores["sistolica"] = it }
        rango(diastolica, 40, 150)?.let { errores["diastolica"] = it }
        rango(saturacion, 50, 100)?.let { errores["saturacion"] = it }
        rango(pulso, 30, 220)?.let { errores["pulso"] = it }
        if (glicemia.isNotBlank()) rango(glicemia, 20, 600)?.let { errores["glicemia"] = it }
        if (errores["sistolica"] == null && errores["diastolica"] == null &&
            diastolica.trim().toInt() >= sistolica.trim().toInt()
        ) {
            errores["diastolica"] = "Debe ser menor que la sistólica"
        }
        return errores
    }

    /** Un motivo por el que el nivel de salud no es normal. El texto nunca incluye valores ni rangos. */
    data class MotivoSalud(val nivel: NivelSalud, val texto: String)

    fun motivosSalud(
        sistolica: Int, diastolica: Int, saturacion: Int, pulso: Int,
        sintomas: Boolean, malDescanso: Boolean, medicamentos: Boolean,
        temperatura: Double? = null, glicemia: Int? = null, halito: Boolean = false
    ): List<MotivoSalud> = buildList {
        if (saturacion < 92) add(MotivoSalud(NivelSalud.CRITICO, "Saturación de oxígeno baja"))
        else if (saturacion < 95) add(MotivoSalud(NivelSalud.ALERTA, "Saturación de oxígeno por debajo de lo esperado"))

        if (sistolica >= 160 || diastolica >= 100) add(MotivoSalud(NivelSalud.CRITICO, "Presión arterial muy elevada"))
        else if (sistolica >= 140 || diastolica >= 90) add(MotivoSalud(NivelSalud.ALERTA, "Presión arterial elevada"))

        if (pulso < 45 || pulso > 120) add(MotivoSalud(NivelSalud.CRITICO, "Frecuencia cardíaca fuera del rango seguro"))
        else if (pulso < 55 || pulso > 100) add(MotivoSalud(NivelSalud.ALERTA, "Frecuencia cardíaca alterada"))

        if (temperatura != null) {
            if (temperatura >= 38.0 || temperatura < 35.0) add(MotivoSalud(NivelSalud.CRITICO, "Temperatura corporal fuera del rango seguro"))
            else if (temperatura >= 37.5 || temperatura < 35.5) add(MotivoSalud(NivelSalud.ALERTA, "Temperatura corporal alterada"))
        }
        if (glicemia != null) {
            if (glicemia < 70 || glicemia >= 200) add(MotivoSalud(NivelSalud.CRITICO, "Glicemia fuera del rango seguro"))
            else if (glicemia >= 140) add(MotivoSalud(NivelSalud.ALERTA, "Glicemia elevada"))
        }

        if (halito) add(MotivoSalud(NivelSalud.CRITICO, "Hálito alcohólico o consumo de sustancias"))
        if (sintomas) add(MotivoSalud(NivelSalud.CRITICO, "Síntomas informados antes de la inmersión"))
        if (malDescanso) add(MotivoSalud(NivelSalud.ALERTA, "Descanso insuficiente"))
        if (medicamentos) add(MotivoSalud(NivelSalud.ALERTA, "Consumo reciente de alcohol o medicamentos"))
    }

    fun nivelSalud(
        sistolica: Int, diastolica: Int, saturacion: Int, pulso: Int,
        sintomas: Boolean, malDescanso: Boolean, medicamentos: Boolean,
        temperatura: Double? = null, glicemia: Int? = null, halito: Boolean = false
    ): NivelSalud {
        val motivos = motivosSalud(sistolica, diastolica, saturacion, pulso, sintomas, malDescanso, medicamentos, temperatura, glicemia, halito)
        return when {
            motivos.any { it.nivel == NivelSalud.CRITICO } -> NivelSalud.CRITICO
            motivos.isNotEmpty() -> NivelSalud.ALERTA
            else -> NivelSalud.OK
        }
    }

    /** Motivos del nivel de salud de un buzo (vacío si es normal o aún no se registró). */
    fun motivosDe(p: Participante): List<MotivoSalud> {
        if (!p.saludRegistrada) return emptyList()
        return motivosSalud(
            p.sistolica ?: return emptyList(), p.diastolica ?: return emptyList(),
            p.saturacion ?: return emptyList(), p.pulso ?: return emptyList(),
            p.sintomas, p.malDescanso, p.medicamentos, p.temperatura, p.glicemia, p.halito
        )
    }

    /** Nivel de salud de un buzo, o null si aún no se registra. */
    fun nivelDe(p: Participante): NivelSalud? {
        if (!p.saludRegistrada) return null
        return nivelSalud(
            p.sistolica ?: return null, p.diastolica ?: return null,
            p.saturacion ?: return null, p.pulso ?: return null,
            p.sintomas, p.malDescanso, p.medicamentos, p.temperatura, p.glicemia, p.halito
        )
    }

    /** El peor nivel entre todos los buzos de la faena (null si no hay ninguno registrado). */
    fun peorNivel(niveles: List<NivelSalud?>): NivelSalud? = niveles.filterNotNull().maxByOrNull { it.ordinal }
    // endregion

    // region: checklist
    const val MIN_OBSERVACION = 5

    private val ESTADOS_VALIDOS = setOf(EstadoItem.CUMPLE, EstadoItem.OBSERVADO, EstadoItem.NO_CUMPLE)

    /** Campo de un ítem que puede tener error. La pantalla lo usa para saber a qué campo llevar al usuario. */
    enum class CampoItem { ESTADO, FOTO, OBSERVACION }

    data class ErrorItem(val itemId: Long, val nombre: String, val campo: CampoItem, val mensaje: String)

    /**
    * La foto es obligatoria en los puntos críticos y en cualquier hallazgo (observaciones o no cumple).
    * En el resto de los ítems que cumplen es opcional; la evidencia general de la faena se exige aparte.
    */
    fun fotoObligatoria(item: ItemChequeo): Boolean =
    item.critico || item.estado == EstadoItem.OBSERVADO || item.estado == EstadoItem.NO_CUMPLE

    /** Errores de un ítem, en el orden en que se muestran: opción, foto y observación. */
    fun erroresItem(item: ItemChequeo): List<ErrorItem> = buildList {
        if (item.estado !in ESTADOS_VALIDOS) {
            add(ErrorItem(item.id, item.nombre, CampoItem.ESTADO, "Elige Cumple, Observaciones o No cumple"))
        }
        if (fotoObligatoria(item) && item.fotoUri.isBlank()) {
            add(ErrorItem(item.id, item.nombre, CampoItem.FOTO, "Adjunta una foto de evidencia"))
        }
        val exigeObservacion = item.estado == EstadoItem.OBSERVADO || item.estado == EstadoItem.NO_CUMPLE
        if (exigeObservacion && item.observacion.trim().length < MIN_OBSERVACION) {
            add(ErrorItem(item.id, item.nombre, CampoItem.OBSERVACION, "Describe la condición (mín. $MIN_OBSERVACION letras)"))
        }
    }

    /** Todos los errores del checklist, en el orden de los ítems. Vacía = checklist completo. */
    fun erroresChecklist(items: List<ItemChequeo>): List<ErrorItem> = items.flatMap { erroresItem(it) }

    /** Mensaje corto para el primer problema que impide continuar, o null si el checklist está completo. */
    fun errorChecklist(items: List<ItemChequeo>): String? {
        val errores = erroresChecklist(items)
        val primero = errores.firstOrNull() ?: return null
        val itemsConError = errores.map { it.itemId }.distinct().size
        return "Faltan datos en $itemsConError ítem(s). Primero: «${primero.nombre}» — ${primero.mensaje}"
    }

    /** Evidencias generales (solo cámara) que aún faltan en la faena. */
    fun evidenciasFaltantes(r: PreChequeo): List<String> = buildList {
        if (r.fotoEquipo.isBlank()) add("Equipo de buceo")
        if (r.fotoBuzos.isBlank()) add("Buzos equipados")
        if (r.fotoCheck.isBlank()) add("Check pre-buceo firmado")
    }
    // endregion

    // region: resultado
    /**
    * Semáforo de la faena. Rojo (no apto): falla un punto crítico o la salud de algún buzo es crítica.
    * Amarillo: hay observaciones o alertas de salud. Verde: todo conforme.
    */
    fun calcularResultado(items: List<ItemChequeo>, salud: NivelSalud?): Resultado {
        val falloCritico = items.any { it.critico && it.estado == EstadoItem.NO_CUMPLE }
        if (falloCritico || salud == NivelSalud.CRITICO) return Resultado.REQUIERE_REVISION
        val hayObservaciones = items.any {
            it.estado == EstadoItem.OBSERVADO || it.estado == EstadoItem.NO_CUMPLE
        } || salud == NivelSalud.ALERTA
        return if (hayObservaciones) Resultado.OBSERVADO else Resultado.CUMPLE
    }

    /** Alertas del checklist; [nombres] (id del buzo -> nombre) permite indicar de quién es cada ítem personal. */
    fun alertas(items: List<ItemChequeo>, nombres: Map<Long, String> = emptyMap()): List<String> {
        fun de(i: ItemChequeo) = i.participanteId?.let { id -> nombres[id]?.let { " ($it)" } }.orEmpty()
        val lista = mutableListOf<String>()
        items.filter { it.estado == EstadoItem.NO_CUMPLE }.forEach {
            lista += "No cumple${if (it.critico) " (crítico)" else ""}: ${it.nombre}${de(it)}"
        }
        items.filter { it.estado == EstadoItem.OBSERVADO }.forEach { lista += "Observado: ${it.nombre}${de(it)}" }
        return lista
    }
    // endregion

    // region: post-chequeo
    val CONDICIONES_POST = listOf("Sin novedad", "Molestias leves", "Requiere atención", "No realizó inmersión")

    /**
    * Validación del post-chequeo de un buzo. Claves: condicion, saturacion, profundidad, tiempo, vDesc, vAsc.
    * Los datos del dispositivo de seguimiento se exigen solo al buzo operativo (el de emergencia no desciende).
    */
    fun validarPostBuzo(
        funcion: FuncionBuzo, condicion: String, saturacion: String,
        profundidad: String, tiempo: String, vDesc: String, vAsc: String, v2: Boolean = false
    ): Map<String, String> {
        val errores = mutableMapOf<String, String>()
        if (condicion.isBlank()) errores["condicion"] = "Selecciona la condición final"
        if (saturacion.isNotBlank()) rango(saturacion, 50, 100)?.let { errores["saturacion"] = it }
        if ((v2 || funcion == FuncionBuzo.OPERATIVO) && condicion != "No realizó inmersión") {
            rango(profundidad, 1, 100)?.let { errores["profundidad"] = it }
            rango(tiempo, 1, 600)?.let { errores["tiempo"] = it }
            rango(vDesc, 0, 100)?.let { errores["vDesc"] = it }
            rango(vAsc, 0, 100)?.let { errores["vAsc"] = it }
        }
        return errores
    }

    /** Si algún buzo no quedó "Sin novedad", la observación de cierre es obligatoria. */
    fun validarObservacionPost(condiciones: List<String>, observacion: String): String? {
        val hayNovedad = condiciones.any {
            it.isNotBlank() && it !in listOf(CONDICIONES_POST.first(), "No realizó inmersión")
        }
        return if (hayNovedad && observacion.trim().length < 5) "Describe lo ocurrido (mín. 5 letras)" else null
    }

    /** Alarmas de la inmersión según los datos del dispositivo de seguimiento. */
    fun alarmasInmersion(p: Participante, profundidadPrevista: Int): List<String> = buildList {
        val prof = p.postProfundidad
        if (prof != null) {
            if (prof > p.categoria.profundidadMax) add("Profundidad sobre el máximo de su categoría")
            else if (prof > profundidadPrevista) add("Profundidad sobre la planificada")
        }
        val desc = p.postVelDescenso
        if (desc != null && desc > VEL_MAX_DESCENSO) add("Velocidad de descenso sobre el máximo ($VEL_MAX_DESCENSO m/min)")
        val asc = p.postVelAscenso
        if (asc != null && asc > VEL_MAX_ASCENSO) add("Velocidad de ascenso sobre el máximo ($VEL_MAX_ASCENSO m/min)")
    }
    // endregion
}
