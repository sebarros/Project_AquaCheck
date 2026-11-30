package cl.aquacheck.util

import cl.aquacheck.model.Buzo
import cl.aquacheck.model.CategoriaBuzo
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.FuncionBuzo
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.model.NivelSalud
import cl.aquacheck.model.Participante
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.model.Resultado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasChecklistTest {

    private fun item(estado: EstadoItem, obs: String = "", foto: String = "file:///f.jpg", critico: Boolean = true) =
    ItemChequeo(id = 1, preChequeoId = 1, categoria = "C", nombre = "Regulador", critico = critico,
        estado = estado, observacion = obs, fotoUri = foto)

    // region: checklist y fotos

    @Test
    fun puntoCriticoSinFoto_pideFoto() {
        val errores = Reglas.erroresItem(item(EstadoItem.CUMPLE, foto = ""))
        assertEquals(listOf(Reglas.CampoItem.FOTO), errores.map { it.campo })
    }

    @Test
    fun puntoNoCriticoQueCumple_noExigeFoto() {
        assertTrue(Reglas.erroresItem(item(EstadoItem.CUMPLE, foto = "", critico = false)).isEmpty())
    }

    @Test
    fun puntoNoCriticoConHallazgo_exigeFotoYObservacion() {
        val errores = Reglas.erroresItem(item(EstadoItem.OBSERVADO, foto = "", critico = false))
        assertEquals(listOf(Reglas.CampoItem.FOTO, Reglas.CampoItem.OBSERVACION), errores.map { it.campo })
    }

    @Test
    fun cumpleConFoto_noTieneErrores() {
        assertTrue(Reglas.erroresItem(item(EstadoItem.CUMPLE)).isEmpty())
    }

    @Test
    fun observadoSinTexto_pideObservacion() {
        val errores = Reglas.erroresItem(item(EstadoItem.OBSERVADO, obs = "ab"))
        assertEquals(listOf(Reglas.CampoItem.OBSERVACION), errores.map { it.campo })
    }

    @Test
    fun pendiente_pideOpcionYFoto() {
        val errores = Reglas.erroresItem(item(EstadoItem.PENDIENTE, foto = ""))
        assertEquals(listOf(Reglas.CampoItem.ESTADO, Reglas.CampoItem.FOTO), errores.map { it.campo })
    }

    @Test
    fun noCumpleConTodo_esValido() {
        assertTrue(Reglas.erroresChecklist(listOf(item(EstadoItem.NO_CUMPLE, obs = "Válvula con fuga"))).isEmpty())
    }

    @Test
    fun evidenciasGenerales_seExigenLasTres() {
        val r = PreChequeo(centro = "c", fecha = "f", hora = "h", buzo = "b", supervisor = "s")
        assertEquals(listOf("Equipo de buceo", "Buzos equipados", "Check pre-buceo firmado"), Reglas.evidenciasFaltantes(r))
        assertTrue(Reglas.evidenciasFaltantes(r.copy(fotoEquipo = "a", fotoBuzos = "b", fotoCheck = "c")).isEmpty())
    }

    // endregion

    // region: resultado (semáforo)

    private fun punto(critico: Boolean, estado: EstadoItem) =
    ItemChequeo(id = 1, preChequeoId = 1, categoria = "C", nombre = "P", critico = critico, estado = estado)

    @Test
    fun todoCumple_conSaludNormal_esApto() {
        val items = listOf(punto(true, EstadoItem.CUMPLE), punto(false, EstadoItem.CUMPLE))
        assertEquals(Resultado.CUMPLE, Reglas.calcularResultado(items, NivelSalud.OK))
    }

    @Test
    fun noCumpleEnPuntoNoCritico_esAptoConObservaciones() {
        val items = listOf(punto(true, EstadoItem.CUMPLE), punto(false, EstadoItem.NO_CUMPLE))
        assertEquals(Resultado.OBSERVADO, Reglas.calcularResultado(items, NivelSalud.OK))
    }

    @Test
    fun noCumpleEnPuntoCritico_esNoApto() {
        val items = listOf(punto(true, EstadoItem.NO_CUMPLE), punto(false, EstadoItem.CUMPLE))
        assertEquals(Resultado.REQUIERE_REVISION, Reglas.calcularResultado(items, NivelSalud.OK))
    }

    @Test
    fun saludCritica_esNoApto_aunqueElChecklistCumpla() {
        assertEquals(Resultado.REQUIERE_REVISION, Reglas.calcularResultado(listOf(punto(true, EstadoItem.CUMPLE)),
                NivelSalud.CRITICO))
    }

    @Test
    fun saludEnAlerta_esAptoConObservaciones() {
        assertEquals(Resultado.OBSERVADO, Reglas.calcularResultado(listOf(punto(true, EstadoItem.CUMPLE)),
                NivelSalud.ALERTA))
    }

    @Test
    fun peorNivel_tomaElMasGrave() {
        assertEquals(NivelSalud.CRITICO, Reglas.peorNivel(listOf(NivelSalud.OK, NivelSalud.CRITICO, null)))
        assertEquals(null, Reglas.peorNivel(listOf(null, null)))
    }

    @Test
    fun plantilla_soloLosPuntosDeAireYRescateSonCriticos() {
        val criticos = ChecklistBase.items.filter { it.critico }.map { it.nombre }.toSet()
        assertEquals(
            setOf(
                "Regulador", "Botella de emergencia", "Umbilical (aire + comunicaciones)",
                "Compresor operativo", "Filtros Kaeser en buen estado", "Toma de aire alejada del motor del compresor",
                "Buzo de emergencia disponible y equipado", "Oxígeno de contingencia disponible"
            ),
            criticos
        )
    }

    // endregion

    // region: salud

    @Test
    fun signosNormales_noSonCriticos() {
        assertEquals(NivelSalud.OK, Reglas.nivelSalud(120, 80, 98, 72, sintomas = false, malDescanso = false,
                medicamentos = false))
    }

    @Test
    fun saludConSintomas_esCritica_yNombraElMotivo() {
        val motivos = Reglas.motivosSalud(120, 80, 98, 72, sintomas = true, malDescanso = false, medicamentos = false)
        assertEquals(NivelSalud.CRITICO, Reglas.nivelSalud(120, 80, 98, 72, true, false, false))
        assertEquals(listOf("Síntomas informados antes de la inmersión"), motivos.map { it.texto })
    }

    @Test
    fun saludConMalDescanso_esAlerta_noCritica() {
        assertEquals(NivelSalud.ALERTA, Reglas.nivelSalud(120, 80, 98, 72, false, true, false))
    }

    @Test
    fun halitoAlcoholico_esCritico() {
        assertEquals(NivelSalud.CRITICO, Reglas.nivelSalud(120, 80, 98, 72, false, false, false, halito = true))
    }

    @Test
    fun temperaturaYGlicemiaNormales_noAgreganMotivos() {
        assertTrue(Reglas.motivosSalud(118, 76, 99, 64, false, false, false, temperatura = 36.5, glicemia = 95).isEmpty())
    }

    @Test
    fun fiebre_esCritica() {
        assertEquals(NivelSalud.CRITICO, Reglas.nivelSalud(120, 80, 98, 72, false, false, false, temperatura = 38.4))
    }

    @Test
    fun mensajesDeSalud_noRevelanRangos() {
        val errores = Reglas.validarSalud("400", "20", "10", "500", temperatura = "60", glicemia = "5000")
        assertEquals(setOf("sistolica", "diastolica", "saturacion", "pulso", "temperatura", "glicemia"),
            errores.keys)
        errores.values.forEach {
            mensaje ->
            assertFalse(mensaje, mensaje.any { it.isDigit() })
            assertFalse(mensaje, mensaje.contains("entre", ignoreCase = true))
        }
    }

    @Test
    fun saludValida_noTieneErrores_yGlicemiaEsOpcional() {
        assertTrue(Reglas.validarSalud("120", "80", "98", "70", temperatura = "36,6", glicemia = "").isEmpty())
    }

    // endregion

    // region: buzos, faena y AST

    private fun buzo(
        id: Long = 1, categoria: CategoriaBuzo = CategoriaBuzo.INTERMEDIO, edad: Int = 30,
        examen: Boolean = true, test: Boolean = false, nota: Int? = 90, restriccion: String = ""
    ) = Buzo(id = id, nombre = "Buzo $id", categoria = categoria, empresa = "E", edad = edad,
        examenVigente = examen, testEsfuerzo = test, notaEscuela = nota, restriccion = restriccion)

    @Test
    fun buzoConAntecedentesAlDia_estaHabilitado() {
        assertTrue(Reglas.estaHabilitado(buzo()))
    }

    @Test
    fun buzoMayorDe45_sinTestDeEsfuerzo_noEstaHabilitado() {
        assertFalse(Reglas.estaHabilitado(buzo(edad = 50, test = false)))
        assertTrue(Reglas.estaHabilitado(buzo(edad = 50, test = true)))
    }

    @Test
    fun examenVencido_notaBaja_yRestriccion_inhabilitan() {
        assertFalse(Reglas.estaHabilitado(buzo(examen = false)))
        assertFalse(Reglas.estaHabilitado(buzo(nota = 40)))
        assertFalse(Reglas.estaHabilitado(buzo(nota = null)))
        assertFalse(Reglas.estaHabilitado(buzo(restriccion = "Suspendido")))
    }

    @Test
    fun categoriaBasica_noPuedeOperarAMasDe20m() {
        assertTrue(Reglas.motivosHabilitacion(buzo(categoria = CategoriaBuzo.BASICO), 20).isEmpty())
        assertFalse(Reglas.motivosHabilitacion(buzo(categoria = CategoriaBuzo.BASICO), 25).isEmpty())
        assertTrue(Reglas.motivosHabilitacion(buzo(categoria = CategoriaBuzo.INTERMEDIO), 36).isEmpty())
        assertFalse(Reglas.motivosHabilitacion(buzo(categoria = CategoriaBuzo.INTERMEDIO), 37).isEmpty())
    }

    @Test
    fun faenaValida_conDosBuzosDistintosYHabilitados() {
        val errores = Reglas.validarFaena("Centro", "Empresa", "Juan Pérez", "30", buzo(1), buzo(2))
        assertTrue(errores.toString(), errores.isEmpty())
    }

    @Test
    fun faena_exigeTodosLosCamposYDosBuzos() {
        val errores = Reglas.validarFaena("", "", "", "", null, null)
        assertEquals(setOf("centro", "empresa", "supervisorBuceo", "profundidad", "operativo", "emergencia"),
            errores.keys)
    }

    @Test
    fun faena_rechazaBuzoRepetidoOCategoriaInsuficiente() {
        val repetido = Reglas.validarFaena("C", "E", "Juan Pérez", "20", buzo(1), buzo(1))
        assertEquals(setOf("emergencia"), repetido.keys)
        val basico = Reglas.validarFaena("C", "E", "Juan Pérez", "30", buzo(1), buzo(2, categoria = CategoriaBuzo.BASICO))
        assertEquals(setOf("emergencia"), basico.keys)
    }

    @Test
    fun ast_exigeTipoPasosConControlYConfirmaciones() {
        val vacio = Reglas.validarAst("", emptyList(), false, false)
        assertEquals(setOf("tipo", "pasos", "entiende", "permisos"), vacio.keys)
        val pasos = listOf("Montar equipos" to "Revisión visual", "Probar comunicación" to "", "Ejecutar tarea" to "Supervisión")
        assertEquals(setOf("paso_1_ctrl"), Reglas.validarAst("Reparación", pasos, true, true).keys)
    }

    @Test
    fun ast_completoEsValido() {
        val pasos = listOf("Montar equipos" to "Revisión visual", "Probar comunicación" to "Prueba de audio",
            "Ejecutar tarea" to "Supervisión")
        assertTrue(Reglas.validarAst("Reparación", pasos, true, true).isEmpty())
    }

    @Test
    fun validarBuzo_pideLosDatosDeLaFicha() {
        assertEquals(setOf("nombre", "empresa", "edad", "nota"), Reglas.validarBuzo("", "", "", "").keys)
        assertTrue(Reglas.validarBuzo("Marcelo Andrade", "E", "34", "90").isEmpty())
    }

    // endregion

    // region: post-chequeo

    private fun participante(funcion: FuncionBuzo = FuncionBuzo.OPERATIVO, desc: Int? = null, asc: Int? = null,
        prof: Int? = null) =
    Participante(preChequeoId = 1, buzoId = 1, nombre = "B", categoria = CategoriaBuzo.INTERMEDIO, funcion = funcion,
        postProfundidad = prof, postVelDescenso = desc, postVelAscenso = asc)

    @Test
    fun postOperativo_exigeLosDatosDelDispositivo_peroElDeEmergenciaNo() {
        val operativo = Reglas.validarPostBuzo(FuncionBuzo.OPERATIVO, "Sin novedad", "", "", "", "", "")
        assertEquals(setOf("profundidad", "tiempo", "vDesc", "vAsc"), operativo.keys)
        assertTrue(Reglas.validarPostBuzo(FuncionBuzo.EMERGENCIA, "Sin novedad", "", "", "", "", "").isEmpty())
    }

    @Test
    fun velocidades_sobreElMaximo_generanAlarma() {
        val alarmas = Reglas.alarmasInmersion(participante(desc = 30, asc = 12, prof = 30), 30)
        assertEquals(2, alarmas.size)
        assertTrue(Reglas.alarmasInmersion(participante(desc = 20, asc = 8, prof = 30), 30).isEmpty())
    }

    @Test
    fun profundidadSobreLoPlanificado_generaAlarma() {
        assertEquals(1, Reglas.alarmasInmersion(participante(prof = 33), 30).size)
    }

    @Test
    fun observacionDeCierre_esObligatoriaSiHayNovedad() {
        assertEquals(null, Reglas.validarObservacionPost(listOf("Sin novedad", "Sin novedad"), ""))
        assertTrue(Reglas.validarObservacionPost(listOf("Sin novedad", "Molestias leves"), "") != null)
        assertEquals(null, Reglas.validarObservacionPost(listOf("Molestias leves"), "Dolor de oído leve"))
    }

    // endregion

    // region: sello de tiempo automático

    @Test
    fun marcaTiempo_tieneFormatoFechaYHora() {
        val (fecha, hora) = Reglas.marcaTiempo()
        assertTrue(Regex("""\d{2}-\d{2}-\d{4}""").matches(fecha))
        assertTrue(Regex("""\d{2}:\d{2}""").matches(hora))
    }

    // endregion
}
