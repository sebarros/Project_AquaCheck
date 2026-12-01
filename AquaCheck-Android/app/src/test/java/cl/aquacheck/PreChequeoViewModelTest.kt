package cl.aquacheck

import cl.aquacheck.data.remote.*
import cl.aquacheck.data.repository.PreChequeoRepository
import cl.aquacheck.model.*
import cl.aquacheck.viewmodel.*
import io.mockk.*
import cl.aquacheck.util.Almacenamiento
import cl.aquacheck.util.ArchivoExportado
import cl.aquacheck.util.Exportador
import cl.aquacheck.util.FormatoExport
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class PreChequeoViewModelTest {
    private val app = mockk<AquaCheckApp>()
    private val repo = mockk<PreChequeoRepository>(relaxUnitFun = true)
    private val session = mockk<SessionRepository>()
    private val sync = mockk<SyncRepository>()
    private val api = mockk<AquaApi>()
    private val registro = PreChequeo(id = 1, centro = "Centro Calbuco", fecha = "25-11-2026", hora = "12:00",
        buzo = "Buzos ficticios", supervisor = "supervisor")
    private val persona = Participante(id = 1, preChequeoId = 1, buzoId = 1, nombre = "Buzo ficticio",
        categoria = CategoriaBuzo.PROFESIONAL, funcion = FuncionBuzo.OPERATIVO)
    private val item = ItemChequeo(id = 1, preChequeoId = 1, categoria = "Equipo", nombre = "Compresor",
        critico = true, estado = EstadoItem.OBSERVADO, fotoUri = "foto")
    private val supervisor = Usuario("Supervisor", "supervisor", "", Rol.SUPERVISOR)

    @Before fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { app.repositorio } returns repo
        every { app.sesionRepository } returns session
        every { app.syncRepository } returns sync
        every { session.actual() } returns (supervisor to api)
    }
    @After fun finalizar() { Dispatchers.resetMain() }
    private fun cargar(r:PreChequeo = registro, p:Participante = persona):PreChequeoViewModel {
        every { repo.registro(1) } returns flowOf(r)
        every { repo.items(1) } returns flowOf(listOf(item))
        every { repo.participantes(1) } returns flowOf(listOf(p))
        every { repo.pasos(1) } returns flowOf(emptyList())
        return PreChequeoViewModel(app).also { it.cargar(1) }
    }
    @Test fun cargaYMensajes() = runTest {
        val vm = cargar();
        advanceUntilIdle()
        assertEquals(registro, vm.uiState.value.registro)
        assertFalse(vm.uiState.value.cargando)
        vm.cargar(1);
        vm.mostrarMensaje("Prueba");
        assertEquals("Prueba", vm.uiState.value.mensaje)
        vm.consumirMensaje();
        assertNull(vm.uiState.value.mensaje)
        verify(exactly = 1) { repo.registro(1) }
    }
    @Test fun creacionValidaEInvalida() = runTest {
        val vm = PreChequeoViewModel(app)
        vm.crear("", "", "", "", null, null, "supervisor") { fail("No debe crear") }
        assertTrue(vm.uiState.value.errores.isNotEmpty())
        val buzo = Buzo(id = 1, nombre = "Buzo ficticio", categoria = CategoriaBuzo.PROFESIONAL, empresa = "Empresa",
            edad = 30, notaEscuela = 90, imc = 24.0)
        coEvery { repo.crear(any(), any()) } returns 5L
        var id = 0L
        vm.crear("Centro", "Empresa", "Supervisor ficticio", "20", buzo, buzo.copy(id = 2, nombre = "Buzo dos"),
            "supervisor", asistenteBuzo = buzo.copy(id = 4, nombre = "Asistente ficticio"), adicionales = listOf(buzo.copy(id = 3, nombre = "Buzo tres")),
            tiempoPrevisto = "30", tabla = "ESPANOLA", referencia = cl.aquacheck.util.PlanInmersion.REFERENCIA, revisada = true,
            limiteReferencia = "50") { id = it }
        advanceUntilIdle();
        assertEquals(5L, id)
    }
    @Test fun astValidaYGuarda() = runTest {
        val vm = cargar();
        advanceUntilIdle()
        vm.guardarAst("", emptyList(), false, false) { fail("AST incompleto") }
        assertTrue(vm.uiState.value.errores.isNotEmpty())
        var listo = false
        vm.guardarAst("Inspección", listOf("Montar equipo" to "Inspección visual", "Revisar aire" to "Control previo",
                "Finalizar tarea" to "Verificar equipo"), true, true) { listo = true }
        advanceUntilIdle();
        assertTrue(listo)
        coVerify {
            repo.guardarAst(match { it.astCompletado }, match { it.size == 3 })
        }
    }
    @Test fun checklistGuardaBorradoresYRespetaBloqueo() = runTest {
        val vm = cargar();
        advanceUntilIdle()
        assertTrue(vm.erroresChecklist().isNotEmpty())
        assertTrue(vm.erroresChecklist(mapOf(1L to "Revisión pendiente")).isEmpty())
        vm.cambiarEstado(1, EstadoItem.CUMPLE);
        vm.cambiarObservacion(1, "Observación")
        vm.registrarChecklist(mapOf(1L to "Revisión pendiente")) {}
        advanceUntilIdle()
        coVerify {
            repo.actualizarEstado(1, EstadoItem.CUMPLE);
            repo.actualizarObservacion(1, "Revisión pendiente");
            repo.actualizar(match { it.checklistConfirmado })
        }
        val cerrado = cargar(registro.copy(checklistConfirmado = true));
        advanceUntilIdle()
        cerrado.cambiarEstado(1, EstadoItem.NO_CUMPLE);
        cerrado.cambiarObservacion(1, "No debe guardar")
        coVerify(exactly = 0) { repo.actualizarEstado(1, EstadoItem.NO_CUMPLE) }
        coVerify(exactly = 0) { repo.actualizarObservacion(1, "No debe guardar") }
    }
    @Test fun saludValidaEInvalida() = runTest {
        val vm = cargar();
        advanceUntilIdle()
        val datos = DatosSalud("36,5", "120", "80", "98", "70", "", false, false, false, false)
        vm.guardarSalud(1, datos.copy(saturacion = "")) { fail("Salud incompleta") }
        assertTrue(vm.uiState.value.errores.containsKey("saturacion"))
        var listo = false;
        vm.guardarSalud(1, datos) { listo = true };
        advanceUntilIdle()
        assertTrue(listo)
        coVerify {
            repo.actualizarParticipante(match {
                it.saludRegistrada && it.temperatura == 36.5 && it.saturacion == 98
                })
        }
    }
    @Test fun cierreExigeSupervisorYAntecedentes() = runTest {
        val vm = cargar();
        advanceUntilIdle()
        vm.confirmar { fail("Sin antecedentes") }
        assertEquals("Completa AST y salud de todos los buzos", vm.uiState.value.mensaje)
        every { session.actual() } returns (supervisor.copy(rol = Rol.ADMIN) to api)
        vm.confirmar { fail("Rol inválido") }
        assertEquals("Solo el supervisor registra faenas", vm.uiState.value.mensaje)
        every { session.actual() } returns null
        vm.confirmar { fail("Sin sesión") };
        assertEquals("Inicia sesión", vm.uiState.value.mensaje)
    }
    @Test fun cierreEncolaSinAprobarLocalmente() = runTest {
        every { session.actual() } returns (supervisor to api)
        val r = registro.copy(astCompletado = true)
        coEvery { sync.encolar(r, "supervisor") } returnsMany listOf(true, false)
        val vm = cargar(r, persona.copy(saludRegistrada = true));
        advanceUntilIdle()
        var listo = false;
        vm.confirmar { listo = true };
        advanceUntilIdle()
        assertTrue(listo);
        assertFalse(vm.uiState.value.registro!!.cerrado)
        vm.confirmar { fail("Encolado rechazado") };
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.mensaje)
    }
    @Test fun reintentoUsaPropietarioDeLaSesion() = runTest {
        coEvery { sync.reintentar(1, "supervisor") } just Runs
        val vm = cargar()
        advanceUntilIdle()
        vm.reintentarSync(); advanceUntilIdle()
        every { session.actual() } returns null
        vm.reintentarSync(); advanceUntilIdle()
        coVerify(exactly = 1) { sync.reintentar(1, "supervisor") }
    }
    @Test fun astEnviadoYSaludRegistradaNoSeSobrescriben() = runTest {
        val vm = cargar(registro.copy(remotoId = "f"), persona.copy(saludRegistrada = true))
        advanceUntilIdle()
        var ast = false; var salud = false; var checklist = false
        vm.guardarAst("", emptyList(), false, false) { ast = true }
        vm.guardarSalud(1, DatosSalud("", "", "", "", "", "", false, false, false, false)) { salud = true }
        vm.registrarChecklist(emptyMap()) { checklist = true }
        advanceUntilIdle()
        assertTrue(ast && salud && checklist)
        coVerify(exactly = 0) { repo.guardarAst(any(), any()); repo.actualizarParticipante(any()); repo.actualizar(any()) }
    }
    @Test fun astModernoExigeRiesgosEnCadaPaso() = runTest {
        val vm = cargar(registro.copy(asistente = "Asistente"))
        advanceUntilIdle()
        val pasos = listOf("Montar equipo" to "Inspección visual", "Revisar aire" to "Control previo", "Finalizar tarea" to "Verificar equipo")
        vm.guardarAst("Inspección", pasos, true, true) { fail("Faltan riesgos") }
        assertTrue(vm.uiState.value.errores.containsKey("paso_0_riesgo"))
        var ok = false
        vm.guardarAst("Inspección", pasos, true, true, listOf("EQUIPO_CONFIRMADO_V6"), listOf("Falla equipo", "Falta aire", "Caída equipo")) { ok = true }
        advanceUntilIdle()
        assertTrue(ok)
        coVerify { repo.guardarAst(match { it.confirmacionesAst == "EQUIPO_CONFIRMADO_V6" }, match { it.all { paso -> paso.riesgo.isNotBlank() } }) }
    }
    @Test fun inicioYFinOperacionDependenDeRespuestaRemota() = runTest {
        val r = registro.copy(cerrado = true, remotoId = "f", syncEstado = "SINCRONIZADO", syncOwner = "supervisor")
        val remota = FaenaRemota("f", 1, DatosRemotos(2, "Empresa", "Supervisor", 20, "Inspección", true, true,
            emptyList(), emptyList(), emptyList()), "supervisor", true, EvaluacionRemota("CUMPLE", true, emptyList()), null, emptyList())
        coEvery { api.iniciarOperacion("f") } returns remota.copy(estadoRevision = "EN_EJECUCION")
        coEvery { api.terminarOperacion("f") } returns remota.copy(estadoRevision = "POST_PENDIENTE")
        val vm = cargar(r); advanceUntilIdle()
        vm.cambiarFaseOperacion(true); advanceUntilIdle()
        assertEquals("Inicio de operación registrado", vm.uiState.value.mensaje)
        vm.cambiarFaseOperacion(false); advanceUntilIdle()
        assertEquals("Fin de operación registrado", vm.uiState.value.mensaje)
        coVerify { repo.actualizar(match { it.faseOperacion == "EN_EJECUCION" }); repo.actualizar(match { it.faseOperacion == "POST_PENDIENTE" }) }
        coEvery { api.iniciarOperacion("f") } throws java.io.IOException("offline")
        vm.cambiarFaseOperacion(true); advanceUntilIdle()
        assertTrue(vm.uiState.value.mensaje!!.contains("No se pudo registrar"))
        assertFalse(vm.uiState.value.exportando)
    }
    @Test fun cierreNoAutorizadoYParticipacionIncompletaNoSeGuardan() = runTest {
        val vm = cargar(); advanceUntilIdle()
        vm.guardarPostMultiple(emptyMap(), "") { fail("Sin autorización") }
        assertEquals("La faena no está disponible para cierre", vm.uiState.value.mensaje)
        val autorizado = cargar(registro.copy(cerrado = true, syncOwner = "supervisor", syncEstado = "SINCRONIZADO"))
        advanceUntilIdle()
        autorizado.guardarPostMultiple(emptyMap(), "") { fail("Falta participación") }
        assertEquals("Completa la participación de cada integrante", autorizado.uiState.value.mensaje)
        autorizado.guardarPost(emptyMap(), "") { fail("Campos incompletos") }
        assertTrue(autorizado.uiState.value.errores.isNotEmpty())
        coVerify(exactly = 0) { repo.guardarPost(any(), any()) }
    }
    @Test fun archivoDeCamaraBloqueadoSeDescarta() = runTest {
        val vm = cargar(registro.copy(checklistConfirmado = true)); advanceUntilIdle()
        val foto = java.io.File.createTempFile("aqua-foto", ".jpg")
        val general = java.io.File.createTempFile("aqua-general", ".jpg")
        try {
            vm.guardarFotoCamara(1, foto)
            vm.guardarFotoGeneral(SlotEvidencia.EQUIPO, general)
            assertFalse(foto.exists()); assertFalse(general.exists())
            coVerify(exactly = 0) { repo.actualizarFoto(any(), any()); repo.actualizar(any()) }
        } finally { foto.delete(); general.delete() }
    }
    @Test fun faenaEnviadaNoSeElimina() = runTest {
        val vm = cargar(registro.copy(remotoId = "f")); advanceUntilIdle()
        vm.eliminar { fail("No debe eliminar") }
        assertEquals("No se elimina una faena enviada o auditada", vm.uiState.value.mensaje)
        coVerify(exactly = 0) { repo.eliminar(any()) }
    }
    // La E/S de Android está simulada; las esperas usan tiempo real porque el ViewModel usa Dispatchers.IO.
    @Test fun cierreMultipleConservaBitacoraYDevuelveRespaldo() = runTest {
        val vm = cargar(registro.copy(cerrado = true, syncOwner = "supervisor", syncEstado = "SINCRONIZADO"))
        advanceUntilIdle()
        val archivo = ArchivoExportado(mockk<android.net.Uri>(), "informe.pdf", "application/pdf")
        mockkObject(SyncTrabajo, Exportador)
        try {
            every { SyncTrabajo.programar(app) } just Runs
            every { Exportador.exportar(app, any(), any(), any(), any(), FormatoExport.PDF, "_post") } returns archivo
            val inmersion = BitacoraRemota(1, 20, 30, 10, 9, "Sin novedad", "", numero = 1)
            val final = CompletableDeferred<ArchivoExportado?>()
            vm.guardarPostMultiple(mapOf(1L to listOf(inmersion)), " Cierre ") { final.complete(it) }
            assertEquals(archivo, withContext(Dispatchers.IO) { withTimeout(10000) { final.await() } })
            coVerify { repo.guardarPost(match { it.postCompletado && it.syncEstado == "POST_PENDIENTE" && it.postObservacion == "Cierre" },
                match { cl.aquacheck.util.BitacoraLocal.leer(it.single()) == listOf(inmersion) }) }
            verify { SyncTrabajo.programar(app) }
            assertEquals(archivo, vm.uiState.value.ultimoPdf)
        } finally { unmockkObject(SyncTrabajo, Exportador) }
    }
    @Test fun cierreMultipleInformaErrorDePersistencia() = runTest {
        val vm = cargar(registro.copy(cerrado = true, syncOwner = "supervisor", syncEstado = "SINCRONIZADO"))
        advanceUntilIdle()
        coEvery { repo.guardarPost(any(), any()) } throws IllegalStateException("sin espacio")
        vm.guardarPostMultiple(mapOf(1L to listOf(BitacoraRemota(1, null, null, null, null, "No realizó inmersión", ""))), "") { fail("No se guardó") }
        advanceUntilIdle()
        assertFalse(vm.uiState.value.exportando)
        assertEquals("No se pudo guardar el cierre", vm.uiState.value.mensaje)
    }
    @Test fun exportarYReutilizarPdfParaCorreo() = runTest {
        val vm = cargar(); advanceUntilIdle()
        val archivo = ArchivoExportado(mockk<android.net.Uri>(), "informe.pdf", "application/pdf")
        mockkObject(Exportador)
        try {
            every { Exportador.exportar(app, any(), any(), any(), any(), FormatoExport.PDF, "") } returns archivo
            vm.exportar(FormatoExport.PDF)
            withContext(Dispatchers.IO) { withTimeout(10000) { vm.uiState.first { it.archivo == archivo } } }
            vm.consumirArchivo(); assertNull(vm.uiState.value.archivo)
            vm.enviarPorCorreo(); assertEquals(archivo, vm.uiState.value.archivoCorreo)
            vm.consumirArchivoCorreo(); assertNull(vm.uiState.value.archivoCorreo)
            verify(exactly = 1) { Exportador.exportar(app, any(), any(), any(), any(), FormatoExport.PDF, "") }
            every { Exportador.exportar(app, any(), any(), any(), any(), FormatoExport.CSV, "") } throws IllegalStateException("sin espacio")
            vm.exportar(FormatoExport.CSV)
            withContext(Dispatchers.IO) { withTimeout(10000) { vm.uiState.first { it.mensaje == "No se pudo generar el archivo" } } }
            assertFalse(vm.uiState.value.exportando)
        } finally { unmockkObject(Exportador) }
    }
    @Test fun fotoProcesadaSeAsociaYFalloNoSeGuarda() = runTest {
        val vm = cargar(); advanceUntilIdle()
        val foto = java.io.File.createTempFile("aqua-foto", ".jpg")
        val mala = java.io.File.createTempFile("aqua-mala", ".jpg")
        val guardado = CompletableDeferred<Unit>()
        mockkObject(Almacenamiento)
        try {
            every { Almacenamiento.procesarArchivo(foto) } returns true
            every { Almacenamiento.comoTexto(foto) } returns "foto nueva"
            every { Almacenamiento.borrar("foto") } just Runs
            coEvery { repo.actualizarFoto(1, "foto nueva") } coAnswers { guardado.complete(Unit); Unit }
            vm.guardarFotoCamara(1, foto)
            withContext(Dispatchers.IO) { withTimeout(10000) { guardado.await() } }
            every { Almacenamiento.procesarArchivo(mala) } returns false
            vm.guardarFotoGeneral(SlotEvidencia.EQUIPO, mala)
            withContext(Dispatchers.IO) { withTimeout(10000) { vm.uiState.first { it.mensaje == "No se pudo guardar la foto" } } }
            assertFalse(mala.exists())
            coVerify(exactly = 1) { repo.actualizarFoto(1, "foto nueva") }
        } finally { unmockkObject(Almacenamiento); foto.delete(); mala.delete() }
    }

    @Test fun postHistoricoValidaYGuardaParametros() = runTest {
        val vm = cargar(registro.copy(cerrado = true, syncOwner = "supervisor", syncEstado = "SINCRONIZADO"))
        advanceUntilIdle()
        vm.guardarPost(mapOf("1:condicion" to "Molestias leves"), "") { fail("Datos incompletos") }
        advanceUntilIdle()
        assertTrue(vm.uiState.value.errores.containsKey("1:profundidad"))
        assertTrue(vm.uiState.value.errores.containsKey("observacion"))
        coVerify(exactly = 0) { repo.guardarPost(any(), any()) }
        val archivo = ArchivoExportado(mockk<android.net.Uri>(), "post.pdf", "application/pdf")
        mockkObject(SyncTrabajo, Exportador)
        try {
            every { SyncTrabajo.programar(app) } just Runs
            every { Exportador.exportar(app, any(), any(), any(), any(), FormatoExport.PDF, "_post") } returns archivo
            val final = CompletableDeferred<ArchivoExportado?>()
            vm.guardarPost(mapOf("1:condicion" to "Sin novedad", "1:saturacion" to "98",
                "1:profundidad" to "20", "1:tiempo" to "25", "1:vDesc" to "10", "1:vAsc" to "9"), " Cierre ") { final.complete(it) }
            assertEquals(archivo, withContext(Dispatchers.IO) { withTimeout(10000) { final.await() } })
            coVerify(exactly = 1) { repo.guardarPost(match { it.postCompletado && it.syncEstado == "POST_PENDIENTE" && it.postObservacion == "Cierre" },
                match { lista -> lista.single().let { p -> p.postRegistrado && p.postCondicion == "Sin novedad" && p.postSaturacion == 98 && p.postProfundidad == 20 && p.postTiempo == 25 && p.postVelDescenso == 10 && p.postVelAscenso == 9 } }) }
            verify(exactly = 1) { SyncTrabajo.programar(app) }
            assertEquals(archivo, vm.uiState.value.ultimoPdf)
            assertFalse(vm.uiState.value.exportando)
        } finally { unmockkObject(SyncTrabajo, Exportador) }
    }
    @Test fun postHistoricoNoPermiteFaenaNoAutorizadaNiAjena() = runTest {
        val sinAutorizar = cargar(registro.copy(syncOwner = "supervisor", syncEstado = "POR_AUTORIZAR"))
        advanceUntilIdle()
        var llamadas = 0
        sinAutorizar.guardarPost(emptyMap(), "") { assertNull(it); llamadas++ }
        val ajena = cargar(registro.copy(cerrado = true, syncOwner = "otro", syncEstado = "SINCRONIZADO"))
        advanceUntilIdle()
        ajena.guardarPost(emptyMap(), "") { assertNull(it); llamadas++ }
        assertEquals(2, llamadas)
        coVerify(exactly = 0) { repo.guardarPost(any(), any()) }
    }
    @Test fun eliminaBorradorYLiberaSusEvidencias() = runTest {
        val r = registro.copy(fotoEquipo = "equipo", fotoBuzos = "buzos", fotoCheck = "check")
        val vm = cargar(r)
        advanceUntilIdle()
        mockkObject(Almacenamiento)
        try {
            every { Almacenamiento.borrar(any()) } just Runs
            val terminado = CompletableDeferred<Unit>()
            vm.eliminar { terminado.complete(Unit) }
            withContext(Dispatchers.IO) { withTimeout(10000) { terminado.await() } }
            coVerify(exactly = 1) { repo.eliminar(1) }
            listOf("foto", "equipo", "buzos", "check").forEach { uri ->
                verify(exactly = 1) { Almacenamiento.borrar(uri) }
            }
        } finally { unmockkObject(Almacenamiento) }
    }
    @Test fun exportaParaCorreoSinRespaldoPrevio() = runTest {
        val vm = cargar(); advanceUntilIdle()
        val archivo = ArchivoExportado(mockk<android.net.Uri>(), "correo.pdf", "application/pdf")
        mockkObject(Exportador)
        try {
            every { Exportador.exportar(app, any(), any(), any(), any(), FormatoExport.PDF, "") } returns archivo
            vm.enviarPorCorreo()
            withContext(Dispatchers.IO) { withTimeout(10000) { vm.uiState.first { it.archivoCorreo == archivo } } }
            assertNull(vm.uiState.value.archivo)
            assertEquals(archivo, vm.uiState.value.ultimoPdf)
            assertFalse(vm.uiState.value.exportando)
        } finally { unmockkObject(Exportador) }
    }
}
