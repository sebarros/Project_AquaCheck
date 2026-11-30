package cl.aquacheck

import cl.aquacheck.data.remote.*
import cl.aquacheck.data.repository.PreChequeoRepository
import cl.aquacheck.model.*
import cl.aquacheck.viewmodel.*
import io.mockk.*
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
        assertEquals("Completa AST y salud de ambos buzos", vm.uiState.value.mensaje)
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
}
