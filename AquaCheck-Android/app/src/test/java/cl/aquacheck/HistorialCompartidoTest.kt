package cl.aquacheck

import cl.aquacheck.data.remote.*
import cl.aquacheck.data.local.*
import cl.aquacheck.model.*
import cl.aquacheck.viewmodel.*
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.IOException

class HistorialCompartidoTest {
    private val local = PreChequeo(id = 1, centro = "Puerto Montt", fecha = "25-11-2026", hora = "10:00",
        buzo = "Ana", supervisor = "Supervisor", remotoId = "a", syncEstado = "SINCRONIZADO", resultado = Resultado.CUMPLE,
        cerrado = true)
    private val f = FaenaRemota("a", 1, DatosRemotos(2, "Empresa", "Supervisor", 20, "Inspección", true,
            true, emptyList(), emptyList(), emptyList()), "supervisor", true, EvaluacionRemota("CUMPLE",
            true, emptyList()), null, emptyList(), "2026-11-25T10:00:00Z")
    private val u = Usuario("Supervisor", "supervisor", "", Rol.SUPERVISOR)
    private val post = BitacoraRemota(1, 20, 30, 12, 8, "Normal", "")

    @Test fun unionSinDuplicados() {
        assertEquals(listOf(f.copy(id = "b")), faenasSoloRemotas(listOf(local), listOf(f, f.copy(id = "b"),
                f.copy(id = "b"))))
        assertEquals(listOf(local), faenasLocalesVisibles(listOf(local), listOf(f)))
    }
    @Test fun bitacoraRemotaMasRecientePrevaleceSinModificarLocal() {
        val actual = f.copy(bitacoras = listOf(post))
        assertTrue(usarVersionRemota(local, actual))
        assertEquals(listOf(actual), faenasSoloRemotas(listOf(local), listOf(actual)))
        assertTrue(faenasLocalesVisibles(listOf(local), listOf(actual)).isEmpty())
        assertFalse(local.postCompletado)
    }
    @Test fun pendientesYErroresNoSeReemplazan() {
        val actual = f.copy(bitacoras = listOf(post))
        for (estado in listOf("LOCAL", "PENDIENTE", "POST_PENDIENTE", "ERROR", "BLOQUEADO")) {
            val p = local.copy(syncEstado = estado)
            assertFalse(usarVersionRemota(p, actual))
            assertEquals(listOf(p), faenasLocalesVisibles(listOf(p), listOf(actual)))
            assertTrue(faenasSoloRemotas(listOf(p), listOf(actual)).isEmpty())
        }
    }
    @Test fun filtroCompartidoYBusqueda() {
        val s = HistorialUiState(listOf(local), bandeja = BandejaRemota(listOf(f, f.copy(id = "b")), centros = listOf(CentroRemoto(2,
                "Puerto Montt"))))
        assertEquals(2, s.cantidad(FiltroHistorial.TODOS))
        assertEquals(listOf("b"), s.copy(busqueda = "puerto", filtro = FiltroHistorial.CUMPLE).remotasVisibles.map { it.id })
        assertTrue(s.copy(busqueda = "otro").remotasVisibles.isEmpty())
    }
    @Test fun ambitosDiferentes() {
        assertNotEquals(ambitoHistorial(u), ambitoHistorial(u.copy(rol = Rol.JEFE_CENTRO, centroId = 2)))
        assertNotEquals(ambitoHistorial(u.copy(centroId = 2)), ambitoHistorial(u.copy(centroId = 3)))
        assertNotEquals(ambitoHistorial(u), ambitoHistorial(u.copy(usuario = "otro")))
    }
    private fun daoMemoria(): HistorialCacheDao {
        val filas = mutableMapOf<Pair<String, String>, HistorialCache>()
        val dao = mockk<HistorialCacheDao>()
        coEvery { dao.obtener(any(), any()) } answers { filas[firstArg<String>() to secondArg<String>()] }
        coEvery { dao.guardar(any()) } answers {
            val r = firstArg<HistorialCache>();
            filas[r.ambito to r.clave] = r;
            Unit
        }
        coEvery { dao.limpiar(any()) } answers {
            val a = firstArg<String>();
            filas.keys.removeAll { it.first == a };
            Unit
        }
        coEvery { dao.eliminar(any(), any()) } answers {
            filas.remove(firstArg<String>() to secondArg<String>());
            Unit
        }
        return dao
    }
    @Test fun guardaYRecuperaSinConexion() = runTest {
        val api = mockk<AquaApi>()
        coEvery { api.faenas() } returns listOf(f)
        coEvery { api.alertas() } returns emptyList()
        coEvery { api.centros() } returns emptyList()
        coEvery { api.buzos() } returns emptyList()
        val repo = HistorialCompartidoRepository(daoMemoria())
        val online = repo.actualizar(u, api)
        assertFalse(online.desdeCache)
        coEvery { api.faenas() } throws IOException("offline")
        val offline = repo.actualizar(u, api)
        assertTrue(offline.desdeCache)
        assertEquals(online.datos, offline.datos)
        assertEquals(online.actualizado, offline.actualizado)
        assertNull(repo.cache(u.copy(usuario = "otro")))
        coEvery { api.faena("a") } throws IOException("offline")
        val detalle = repo.detalle(u, api, "a")
        assertTrue(detalle.desdeCache)
        assertEquals("DETALLE_NO_DESCARGADO", detalle.datos.revision.estado)
        assertEquals(f, detalle.datos.faena)
        coEvery { api.faenas() } throws HttpException(Response.error<List<FaenaRemota>>(403, "Forbidden".toResponseBody()))
        try {
            repo.actualizar(u, api);
            fail("403 no debe devolver copia")
        } catch (e:HttpException) { assertEquals(403, e.code()) }
        assertNull(repo.cache(u))
    }
    @Test fun novedadesReutilizanCatalogoYPrimeraConsultaLoDescarga() = runTest {
        val api = mockk<AquaApi>()
        coEvery { api.faenas() } returnsMany listOf(listOf(f), listOf(f.copy(version = 2)))
        coEvery { api.alertas() } returns emptyList()
        coEvery { api.centros() } returns listOf(CentroRemoto(2, "Centro"))
        coEvery { api.buzos() } returns emptyList()
        val repo = HistorialCompartidoRepository(daoMemoria())
        val primera = repo.novedades(u, api)
        val segunda = repo.novedades(u, api)
        assertEquals(2L, segunda.datos.faenas.single().version)
        assertEquals(primera.datos.centros, segunda.datos.centros)
        coVerify(exactly = 1) { api.centros(); api.buzos() }
    }
    @Test fun detalleCacheSeEliminaSiYaNoEstaEnBandeja() = runTest {
        val api = mockk<AquaApi>()
        val repo = HistorialCompartidoRepository(daoMemoria())
        coEvery { api.faenas() } returns listOf(f)
        coEvery { api.alertas() } returns emptyList()
        coEvery { api.centros() } returns emptyList()
        coEvery { api.buzos() } returns emptyList()
        coEvery { api.faena("a") } returns Response.success(f)
        coEvery { api.revision("a") } returns RevisionRemota("AUTORIZADA", emptyList())
        coEvery { api.evidencias("a") } returns emptyList()
        repo.actualizar(u, api)
        assertFalse(repo.detalle(u, api, "a").desdeCache)
        coEvery { api.faena("a") } throws IOException("offline")
        assertTrue(repo.detalle(u, api, "a").desdeCache)
        coEvery { api.faenas() } returns emptyList()
        repo.actualizar(u, api)
        try { repo.detalle(u, api, "a"); fail("No debe mostrar detalle retirado") }
        catch (e: IOException) { assertEquals("offline", e.message) }
    }
    @Test fun erroresTemporalesUsanCopiaPeroNoUn404() = runTest {
        val api = mockk<AquaApi>()
        val repo = HistorialCompartidoRepository(daoMemoria())
        coEvery { api.faenas() } returns listOf(f)
        coEvery { api.alertas() } returns emptyList()
        coEvery { api.centros() } returns emptyList()
        coEvery { api.buzos() } returns emptyList()
        repo.actualizar(u, api)
        for (codigo in listOf(429, 503)) {
            coEvery { api.faenas() } throws HttpException(Response.error<List<FaenaRemota>>(codigo, "".toResponseBody()))
            assertTrue(repo.novedades(u, api).desdeCache)
        }
        coEvery { api.faenas() } throws HttpException(Response.error<List<FaenaRemota>>(404, "".toResponseBody()))
        try { repo.novedades(u, api); fail("404 no debe usar copia") }
        catch (e: HttpException) { assertEquals(404, e.code()) }
        assertNull(repo.cache(u))
    }
}
