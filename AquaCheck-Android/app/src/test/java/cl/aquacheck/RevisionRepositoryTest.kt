package cl.aquacheck

import cl.aquacheck.data.remote.*
import cl.aquacheck.viewmodel.RevisionViewModel
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import retrofit2.Response
import retrofit2.HttpException
import okhttp3.ResponseBody.Companion.toResponseBody
import kotlinx.coroutines.CompletableDeferred

@OptIn(ExperimentalCoroutinesApi::class)
class RevisionRepositoryTest {
    private val api = mockk<AquaApi>()
    private val item = ItemRemoto(1, "Máscara facial con comunicaciones", "OBSERVADO", "Revisar equipo",
        "foto")
    private val critico = ItemRemoto(1, "Regulador", "NO_CUMPLE", "Falla crítica", "foto2")
    private val f = FaenaRemota("id", 3, DatosRemotos(2, "Empresa", "Supervisor", 20, "Inspección", true,
            true, emptyList(), emptyList(), listOf(item, critico)), "supervisor", false, EvaluacionRemota("OBSERVADO",
            false, listOf("Observación")), null, emptyList())
    private val rev = RevisionRemota("CORRECCION_SOLICITADA", emptyList())
    @Before fun setup() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun teardown() { Dispatchers.resetMain() }
    @Test fun bandejaYDetalle() = runTest {
        coEvery { api.faenas() } returns listOf(f)
        coEvery { api.alertas() } returns emptyList()
        coEvery { api.centros() } returns listOf(CentroRemoto(2, "Centro"))
        coEvery { api.faena("id") } returns Response.success(f)
        coEvery { api.revision("id") } returns rev
        coEvery { api.evidencias("id") } returns emptyList()
        val vm = RevisionViewModel(RevisionRepository(api))
        vm.actualizar();
        advanceUntilIdle();
        assertEquals(listOf(f), vm.state.value.bandeja.faenas)
        vm.abrir("id");
        advanceUntilIdle();
        assertEquals(rev, vm.state.value.detalle?.revision)
        vm.cerrar();
        assertNull(vm.state.value.detalle)
    }
    @Test fun solicitudIncluyeVersion() = runTest {
        coEvery {
            api.solicitar("id", SolicitudRevisionRemota(3, "Corregir equipo"))
        } returns rev
        assertEquals(rev, RevisionRepository(api).solicitar(f, "  Corregir equipo  "))
    }
    @Test fun corrigeSoloItemPermitido() = runTest {
        coEvery { api.corregir("id", any()) } returns f
        val repo = RevisionRepository(api)
        repo.corregir(f, setOf(0), "Corrección documentada")
        coVerify {
            api.corregir("id", match {
                it.version == 3L && it.items[0].estado == "CUMPLE" && it.items[0].evidenciaId == "foto" && it.items[1] == critico
                })
        }
        try {
            repo.corregir(f, setOf(1), "Intento crítico");
            fail("No debe corregir crítico")
        } catch (_: IllegalArgumentException) { }
        coVerify(exactly = 1) { api.corregir(any(), any()) }
    }
    @Test fun falloServidorNoInventaDatos() = runTest {
        coEvery { api.faenas() } throws java.io.IOException()
        val vm = RevisionViewModel(RevisionRepository(api))
        vm.actualizar();
        advanceUntilIdle();
        assertNotNull(vm.state.value.error);
        assertFalse(vm.state.value.cargando);
        assertTrue(vm.state.value.bandeja.faenas.isEmpty())
    }
    @Test fun novedadesNoDescarganCatalogos() = runTest {
        val anterior = BandejaRemota(centros = listOf(CentroRemoto(2, "Centro")),
            buzos = listOf(BuzoRemoto(1, "Buzo de prueba", "Empresa", "BASICO", 30, true, true, 90, null, 24.0)))
        coEvery { api.faenas() } returns listOf(f)
        coEvery { api.alertas() } returns emptyList()
        val actual = RevisionRepository(api).novedades(anterior)
        assertEquals(listOf(f), actual.faenas)
        assertEquals(anterior.centros, actual.centros)
        assertEquals(anterior.buzos, actual.buzos)
        coVerify(exactly = 0) { api.centros(); api.buzos() }
    }
    @Test fun decisionIncluyeDeclaracionYVersion() = runTest {
        val confirmada = f.copy(cerrado = true, version = 4, estadoRevision = "AUTORIZADA")
        coEvery { api.decidir("id", DecisionRemota(3, "AUTORIZADA", "Revisión interna", "SITPORT: consulta simulada")) } returns confirmada
        assertEquals(confirmada, RevisionRepository(api).decidir(f, "AUTORIZADA", " Revisión interna ", " SITPORT: consulta simulada "))
    }
    @Test fun conflictoMuestraMotivoSinMarcarDetalleComoOffline() = runTest {
        coEvery { api.faena("id") } returns Response.success(f)
        coEvery { api.revision("id") } returns rev
        coEvery { api.evidencias("id") } returns emptyList()
        val motivo = "Falta comprobar el estado del puerto en SITPORT"
        coEvery { api.decidir("id", any()) } throws HttpException(Response.error<FaenaRemota>(409,
            ("{\"message\":\"" + motivo + "\"}").toResponseBody()))
        val vm = RevisionViewModel(RevisionRepository(api))
        vm.abrir("id"); advanceUntilIdle()
        vm.decidir("AUTORIZADA", "Revisión interna"); advanceUntilIdle()
        assertEquals(motivo, vm.state.value.error)
        assertFalse(vm.state.value.detalleCache)
        assertEquals(f, vm.state.value.detalle?.faena)
    }
    @Test fun actualizacionAutomaticaNoBloqueaApertura() = runTest {
        val anterior = BandejaRemota(listOf(f))
        val espera = CompletableDeferred<CopiaHistorial<BandejaRemota>>()
        coEvery { api.faena("id") } returns Response.success(f)
        coEvery { api.revision("id") } returns rev
        coEvery { api.evidencias("id") } returns emptyList()
        val vm = RevisionViewModel(RevisionRepository(api),
            cargarCopia = { CopiaHistorial(anterior, 100L, false) }, cargarNovedades = { espera.await() })
        vm.actualizar(); advanceUntilIdle()
        vm.actualizarAutomatico()
        assertFalse(vm.state.value.cargando)
        vm.abrir("id"); advanceUntilIdle()
        assertEquals(f, vm.state.value.detalle?.faena)
        espera.complete(CopiaHistorial(BandejaRemota(), 200L, false))
        advanceUntilIdle()
        assertEquals(listOf(f), vm.state.value.bandeja.faenas)
    }
    @Test fun alertaRevisada() = runTest {
        val a = AlertaRemota("a", "motivo", "fecha", "REVISADA", "id")
        coEvery { api.revisar("a") } returns a
        assertEquals(a, RevisionRepository(api).revisar("a"))
    }
    @Test fun revisionViewModelSolicitaCorrigeYActualiza() = runTest {
        coEvery { api.faenas() } returns listOf(f)
        coEvery { api.alertas() } returns emptyList()
        coEvery { api.centros() } returns emptyList()
        coEvery { api.faena("id") } returns Response.success(f)
        coEvery { api.revision("id") } returns rev
        coEvery { api.evidencias("id") } returns emptyList()
        coEvery { api.solicitar("id", any()) } returns rev
        coEvery { api.corregir("id", any()) } returns f
        coEvery { api.revisar("a") } returns AlertaRemota("a", "motivo", "fecha", "REVISADA", "id")
        var reconciliaciones = 0
        val vm = RevisionViewModel(RevisionRepository(api), reconciliar = { reconciliaciones++ })
        vm.abrir("id");
        advanceUntilIdle()
        vm.solicitar("Revisión solicitada");
        advanceUntilIdle()
        vm.corregir(setOf(0), "Corrección documentada");
        advanceUntilIdle()
        vm.revisar("a");
        advanceUntilIdle()
        vm.actualizar();
        advanceUntilIdle()
        assertNull(vm.state.value.error)
        assertEquals(4, reconciliaciones)
        coVerify(exactly = 1) {
            api.solicitar("id", any());
            api.corregir("id", any());
            api.revisar("a")
        }
    }
    @Test fun detalleDirectoRecuperaCatalogosDeCopia() = runTest {
        val bandeja = BandejaRemota(faenas = listOf(f), centros = listOf(CentroRemoto(2, "Puerto Montt")),
            buzos = listOf(BuzoRemoto(1, "Buzo de prueba", "Empresa", "BASICO", 30, true, true, 90, null,
                24.0)))
        val detalle = DetalleRemoto(f, rev, emptyList())
        val vm = RevisionViewModel(RevisionRepository(api),
            cargarDetalle = { CopiaHistorial(detalle, 200L, false) },
            leerCopia = { CopiaHistorial(bandeja, 100L, true) })
        vm.abrir("id");
        advanceUntilIdle()
        assertEquals(detalle, vm.state.value.detalle)
        assertEquals(bandeja.centros, vm.state.value.bandeja.centros)
        assertEquals(bandeja.buzos, vm.state.value.bandeja.buzos)
        assertFalse(vm.state.value.detalleCache)
    }
    @Test fun copiaOfflineImpideEscritura() = runTest {
        val copia = CopiaHistorial(BandejaRemota(faenas = listOf(f)), 100L, true)
        val vm = RevisionViewModel(RevisionRepository(api), cargarCopia = { copia }, cargarDetalle = {
            CopiaHistorial(DetalleRemoto(f, rev, emptyList()), 100L, true)
            }, leerCopia = { copia })
        vm.actualizar();
        advanceUntilIdle();
        assertTrue(vm.state.value.desdeCache)
        vm.abrir("id");
        advanceUntilIdle();
        assertTrue(vm.state.value.detalleCache)
        vm.solicitar("Revisión solicitada");
        advanceUntilIdle();
        assertNotNull(vm.state.value.error)
        vm.corregir(setOf(0), "Corrección documentada");
        advanceUntilIdle();
        assertNotNull(vm.state.value.error)
        vm.revisar("a");
        advanceUntilIdle();
        assertNotNull(vm.state.value.error)
        coVerify(exactly = 0) {
            api.solicitar(any(), any());
            api.corregir(any(), any());
            api.revisar(any())
        }
    }
}
