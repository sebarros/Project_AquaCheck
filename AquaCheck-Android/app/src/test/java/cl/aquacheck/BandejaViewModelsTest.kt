package cl.aquacheck

import cl.aquacheck.data.remote.*
import cl.aquacheck.data.repository.*
import cl.aquacheck.model.*
import cl.aquacheck.viewmodel.*
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.*
import org.junit.Assert.*
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class BandejaViewModelsTest {
    private val app = mockk<AquaCheckApp>()
    private val repo = mockk<PreChequeoRepository>()
    private val buzos = mockk<BuzoRepository>()
    private val session = mockk<SessionRepository>()
    private val cache = mockk<HistorialCompartidoRepository>()
    private val sync = mockk<SyncRepository>()
    private val api = mockk<AquaApi>()
    private val u = Usuario("Supervisor", "supervisor", "", Rol.SUPERVISOR)
    private val r = PreChequeo(id = 1, centro = "Centro", fecha = "01-12-2026", hora = "10:00", buzo = "Buzo", supervisor = "Supervisor", syncOwner = "supervisor")
    private val f = FaenaRemota("a", 1, DatosRemotos(2, "Empresa", "Supervisor", 20, "Inspección", true, true,
        emptyList(), emptyList(), emptyList()), "supervisor", false, EvaluacionRemota("CUMPLE", true, emptyList()), null, emptyList())
    private val rev = RevisionRemota("PENDIENTE_REVISION", emptyList())
    private val bandeja = BandejaRemota(faenas = listOf(f), centros = listOf(CentroRemoto(2, "Centro")))
    private val buzo = Buzo(id = 10, nombre = "Buzo ficticio", categoria = CategoriaBuzo.PROFESIONAL, empresa = "Empresa", edad = 35, notaEscuela = 90, imc = 24.0)
    private fun http(codigo: Int, cuerpo: String = "") = HttpException(Response.error<FaenaRemota>(codigo, cuerpo.toResponseBody()))
    @Before fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { app.repositorio } returns repo
        every { app.buzoRepositorio } returns buzos
        every { app.sesionRepository } returns session
        every { app.historialCompartido } returns cache
        every { app.syncRepository } returns sync
        every { session.actual() } returns (u to api)
        every { repo.todos() } returns flowOf(listOf(r, r.copy(id = 2, syncOwner = "otro"), r.copy(id = 3, syncOwner = "")))
        every { buzos.todos() } returns flowOf(listOf(buzo))
        coEvery { cache.cache(u) } returns null
        coEvery { cache.actualizar(u, api) } returns CopiaHistorial(bandeja, 10L, false)
        coEvery { sync.reconciliar(any(), any(), any()) } just Runs
        coEvery { buzos.actualizarCatalogo(any()) } just Runs
        coEvery { api.faenas() } returns listOf(f)
        coEvery { api.alertas() } returns emptyList()
        coEvery { api.centros() } returns bandeja.centros
        coEvery { api.faena("a") } returns Response.success(f)
        coEvery { api.revision("a") } returns rev
        coEvery { api.evidencias("a") } returns emptyList()
    }
    @After fun limpiar() { Dispatchers.resetMain() }

    @Test fun historialFiltraPropietarioYActualizaCatalogos() = runTest {
        val vm = HistorialViewModel(app)
        advanceUntilIdle()
        assertEquals(listOf(1L, 3L), vm.uiState.value.registros.map { it.id })
        vm.buscar("Centro"); vm.filtrar(FiltroHistorial.EN_PROCESO)
        assertEquals(2, vm.uiState.value.visibles.size)
        vm.actualizar(); advanceUntilIdle()
        assertEquals(bandeja, vm.uiState.value.bandeja)
        assertFalse(vm.uiState.value.desdeCache)
        assertFalse(vm.uiState.value.cargando)
        coVerify { sync.reconciliar("supervisor", api, listOf(f)); buzos.actualizarCatalogo(emptyList()) }
    }
    @Test fun historialOfflineNoReconciliaYPermisosLimpianBandeja() = runTest {
        coEvery { cache.cache(u) } returns CopiaHistorial(bandeja, 1L, true)
        coEvery { cache.actualizar(u, api) } returns CopiaHistorial(bandeja, 1L, true)
        val vm = HistorialViewModel(app)
        vm.actualizar(); advanceUntilIdle()
        assertTrue(vm.uiState.value.desdeCache)
        assertEquals(bandeja, vm.uiState.value.bandeja)
        coVerify(exactly = 0) { sync.reconciliar(any(), any(), any()); buzos.actualizarCatalogo(any()) }
        coEvery { cache.actualizar(u, api) } throws http(403)
        vm.actualizar(); advanceUntilIdle()
        assertTrue(vm.uiState.value.bandeja.faenas.isEmpty())
        assertNull(vm.uiState.value.actualizado)
        assertNotNull(vm.uiState.value.error)
    }
    @Test fun historialSinSesionYErrorTemporal() = runTest {
        val vm = HistorialViewModel(app)
        vm.actualizar(); advanceUntilIdle()
        coEvery { cache.actualizar(u, api) } throws IOException("offline")
        vm.actualizar(); advanceUntilIdle()
        assertEquals(bandeja, vm.uiState.value.bandeja)
        assertTrue(vm.uiState.value.desdeCache)
        every { session.actual() } returns null
        vm.actualizar(); advanceUntilIdle()
        coVerify(exactly = 2) { cache.actualizar(u, api) }
    }
    @Test fun buzosValidaCamposYPermisos() = runTest {
        val vm = BuzosViewModel(app)
        advanceUntilIdle()
        vm.buscar("ficticio"); vm.filtrarCategoria(CategoriaBuzo.PROFESIONAL)
        vm.filtrarNoHabilitados(false)
        assertEquals(listOf(buzo), vm.uiState.value.visibles)
        vm.guardar(0, "", buzo.categoria, "", "a", "a", true, false, "", "NaN") { fail("No debe guardar") }
        assertTrue(vm.uiState.value.errores.containsKey("imc"))
        vm.limpiarErrores(); assertTrue(vm.uiState.value.errores.isEmpty())
        vm.guardar(0, buzo.nombre, buzo.categoria, buzo.empresa, "35", "90", true, false, "", "24,0") { fail("Rol no autorizado") }
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.errores["servidor"])
        coVerify(exactly = 0) { buzos.guardarRemoto(any(), any()) }
    }
    @Test fun buzosGuardaConRolAdminYPresentaFalloRemoto() = runTest {
        every { session.actual() } returns (u.copy(rol = Rol.ADMIN) to api)
        coEvery { buzos.guardarRemoto(api, any()) } just Runs
        val vm = BuzosViewModel(app)
        var guardado = false
        vm.guardar(10, " Buzo ficticio ", buzo.categoria, "Empresa", "35", "90", true, true, " Nota ", "24,5") { guardado = true }
        advanceUntilIdle()
        assertTrue(guardado)
        coVerify { buzos.guardarRemoto(api, match { it.id == 10L && it.imc == 24.5 && it.restriccion == "Nota" && it.testEsfuerzo }) }
        coEvery { buzos.guardarRemoto(api, any()) } throws IOException("offline")
        vm.guardar(10, buzo.nombre, buzo.categoria, "Empresa", "35", "90", true, true, "", "24") { fail("Fallo remoto") }
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.errores["servidor"])
    }
    @Test fun decisionExitosaActualizaDetalle() = runTest {
        val autorizada = f.copy(version = 2, cerrado = true, estadoRevision = "AUTORIZADA")
        coEvery { api.decidir("a", any()) } returns autorizada
        val vm = RevisionViewModel(RevisionRepository(api))
        vm.actualizar(); advanceUntilIdle(); vm.abrir("a"); advanceUntilIdle()
        coEvery { api.faena("a") } returns Response.success(autorizada)
        coEvery { api.faenas() } returns listOf(autorizada)
        vm.decidir("AUTORIZADA", "Revisión", "Consulta SITPORT"); advanceUntilIdle()
        assertEquals(autorizada, vm.state.value.detalle?.faena)
        assertEquals(listOf(autorizada), vm.state.value.bandeja.faenas)
        assertNull(vm.state.value.error)
    }
    @Test fun decisionConfirmadaSobreviveFalloDeLectura() = runTest {
        val autorizada = f.copy(version = 2, cerrado = true, estadoRevision = "AUTORIZADA")
        coEvery { api.decidir("a", any()) } returns autorizada
        val vm = RevisionViewModel(RevisionRepository(api))
        vm.actualizar(); advanceUntilIdle(); vm.abrir("a"); advanceUntilIdle()
        coEvery { api.faenas() } throws IOException("offline")
        vm.decidir("AUTORIZADA", "Revisión", "Consulta SITPORT"); advanceUntilIdle()
        assertEquals(autorizada, vm.state.value.detalle?.faena)
        assertTrue(vm.state.value.detalleCache)
        assertTrue(vm.state.value.error!!.contains("Decisión guardada"))
    }
    @Test fun decisionNoRetrocedeVersionConCacheAntigua() = runTest {
        val autorizada = f.copy(version = 2, cerrado = true, estadoRevision = "AUTORIZADA")
        var offline = false
        coEvery { api.decidir("a", any()) } returns autorizada
        val vm = RevisionViewModel(RevisionRepository(api),
            cargarCopia = { CopiaHistorial(bandeja, 10L, offline) },
            cargarDetalle = { CopiaHistorial(DetalleRemoto(f, rev, emptyList()), 10L, offline) })
        vm.actualizar(); advanceUntilIdle(); vm.abrir("a"); advanceUntilIdle()
        offline = true
        vm.decidir("AUTORIZADA", "Revisión", "Consulta SITPORT"); advanceUntilIdle()
        assertEquals(2L, vm.state.value.detalle?.faena?.version)
        assertEquals(2L, vm.state.value.bandeja.faenas.single().version)
        assertNotNull(vm.state.value.error)
    }
    @Test fun erroresHttpNoSeConfundenConAutorizacion() = runTest {
        for (codigo in listOf(400, 401, 403, 404, 500)) {
            val vm = RevisionViewModel(RevisionRepository(api))
            vm.abrir("a"); advanceUntilIdle()
            coEvery { api.decidir("a", any()) } throws http(codigo, "{}")
            vm.decidir("AUTORIZADA", "Revisión"); advanceUntilIdle()
            assertNotNull(vm.state.value.error)
            assertFalse(vm.state.value.cargando)
            if (codigo in listOf(401,403,404)) assertNull(vm.state.value.detalle)
            if (codigo == 400) assertFalse(vm.state.value.detalleCache)
        }
    }
    @Test fun novedadesAutomaticasYRevocacionDePermisos() = runTest {
        val nueva = bandeja.copy(faenas = listOf(f.copy(version = 2)))
        var llamadas = 0
        val vm = RevisionViewModel(RevisionRepository(api), cargarCopia = { CopiaHistorial(bandeja, 10L, false) },
            cargarNovedades = { llamadas++; if (llamadas == 1) CopiaHistorial(nueva, 20L, false) else throw http(403) })
        vm.actualizarAutomatico(); advanceUntilIdle()
        assertEquals(bandeja, vm.state.value.bandeja)
        vm.actualizarAutomatico(); advanceUntilIdle()
        assertEquals(nueva, vm.state.value.bandeja)
        vm.actualizarAutomatico(); advanceUntilIdle()
        assertTrue(vm.state.value.bandeja.faenas.isEmpty())
        assertTrue(vm.state.value.desdeCache)
        assertNull(vm.state.value.actualizado)
        vm.detenerActualizacionAutomatica()
    }
}
