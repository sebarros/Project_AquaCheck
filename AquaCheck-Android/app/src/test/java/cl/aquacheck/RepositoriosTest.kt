package cl.aquacheck

import android.content.Context
import cl.aquacheck.data.local.*
import cl.aquacheck.data.remote.*
import cl.aquacheck.data.repository.*
import cl.aquacheck.model.*
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.async
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.*
import org.junit.Test

class RepositoriosTest {
    private val db = mockk<AquaCheckDatabase>()
    private val buzos = mockk<BuzoDao>(relaxUnitFun = true)
    private val faenas = mockk<PreChequeoDao>(relaxUnitFun = true)
    private val api = mockk<AquaApi>()
    private val buzo = Buzo(nombre = "Buzo ficticio", categoria = CategoriaBuzo.PROFESIONAL, empresa = "Empresa",
        edad = 35, notaEscuela = 90, imc = 24.0)
    private val faena = PreChequeo(id = 1, centro = "Centro Calbuco", fecha = "25-11-2026", hora = "12:00",
        buzo = "Buzo ficticio", supervisor = "supervisor")

    @Test fun catalogoInicialSoloSiVacio() = runTest {
        every { db.buzoDao() } returns buzos
        coEvery { buzos.contar() } returnsMany listOf(0, 1)
        val repo = BuzoRepository(db)
        repo.cargarCatalogoInicial();
        repo.cargarCatalogoInicial()
        coVerify(exactly = 1) { buzos.insertar(any<List<Buzo>>()) }
    }
    @Test fun guardarYObservarBuzos() = runTest {
        every { db.buzoDao() } returns buzos
        every { buzos.observarTodos() } returns flowOf(listOf(buzo))
        coEvery { buzos.insertar(buzo) } returns 2L
        val repo = BuzoRepository(db)
        repo.guardar(buzo);
        repo.guardar(buzo.copy(id = 2))
        assertEquals(listOf(buzo), repo.todos().first())
        coVerify {
            buzos.insertar(buzo);
            buzos.actualizar(buzo.copy(id = 2))
        }
    }
    @Test fun guardarBuzoRemotoNuevoYExistente() = runTest {
        every { db.buzoDao() } returns buzos
        val local = buzo.copy(id = 2)
        every { buzos.observarTodos() } returns flowOf(listOf(local))
        coEvery { buzos.insertar(buzo) } returns 2L
        val remoto = BuzoRemoto(10, buzo.nombre, buzo.empresa, buzo.categoria.name, buzo.edad, true, false,
            90, "", 24.0)
        coEvery { api.buzos() } returns listOf(remoto)
        coEvery { api.crearBuzo(any()) } returns remoto
        coEvery { api.editarBuzo(10, any()) } returns remoto
        val repo = BuzoRepository(db)
        repo.guardarRemoto(api, buzo);
        repo.guardarRemoto(api, local)
        coVerify {
            api.crearBuzo(any());
            api.editarBuzo(10, any());
            buzos.actualizar(local)
        }
    }
    @Test fun consultasYEscriturasFaena() = runTest {
        every { db.dao() } returns faenas
        every { faenas.observarTodos() } returns flowOf(listOf(faena))
        every { faenas.observar(1) } returns flowOf(faena)
        every { faenas.observarItems(1) } returns flowOf(emptyList())
        every { faenas.observarParticipantes(1) } returns flowOf(emptyList())
        every { faenas.observarPasos(1) } returns flowOf(emptyList())
        val repo = PreChequeoRepository(db)
        assertEquals(faena, repo.registro(1).first());
        assertEquals(listOf(faena), repo.todos().first())
        assertTrue(repo.items(1).first().isEmpty());
        assertTrue(repo.participantes(1).first().isEmpty());
        assertTrue(repo.pasos(1).first().isEmpty())
        repo.actualizar(faena);
        repo.actualizarEstado(2, EstadoItem.NO_CUMPLE);
        repo.actualizarObservacion(2, "Revisar");
        repo.actualizarFoto(2, "foto");
        repo.eliminar(1)
        coVerify {
            faenas.actualizar(faena);
            faenas.actualizarEstado(2, EstadoItem.NO_CUMPLE);
            faenas.actualizarObservacion(2, "Revisar");
            faenas.actualizarFoto(2, "foto");
            faenas.eliminar(1)
        }
    }
    @Test fun sincronizacionSinPendientesYPropietarioDistinto() = runTest {
        every { db.dao() } returns faenas
        coEvery { faenas.pendientes("supervisor") } returns emptyList()
        coEvery { faenas.reintentar(1, "supervisor") } returns 0
        val repo = SyncRepository(db, mockk<Context>())
        assertTrue(repo.sincronizar("supervisor", api))
        assertFalse(repo.encolar(faena.copy(syncOwner = "otro"), "supervisor"))
        repo.reintentar(1, "supervisor")
        coVerify(exactly = 0) { faenas.encolar(any(), any(), any()) }
    }
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun sincronizacionesConcurrentesNoLeenLaColaAlMismoTiempo() = runTest {
        every { db.dao() } returns faenas
        val liberar = CompletableDeferred<Unit>()
        var consultas = 0
        coEvery { faenas.pendientes("supervisor") } coAnswers {
            consultas++
            if (consultas == 1) liberar.await()
            emptyList()
        }
        val repo = SyncRepository(db, mockk<Context>())
        val primero = async { repo.sincronizar("supervisor", api) }
        val segundo = async { repo.sincronizar("supervisor", api) }
        runCurrent()
        assertEquals(1, consultas)
        liberar.complete(Unit)
        assertTrue(primero.await())
        assertTrue(segundo.await())
        assertEquals(2, consultas)
    }
    @Test fun consultaMaritimaCentrosYDesconocido() = runTest {
        val marine = mockk<MarineApi>()
        val valor = MarineCurrent("fecha", 1.2, 180.0, 8.0)
        coEvery { marine.consultar(any(), any(), any()) } returns MarineResponse(valor)
        val repo = MarineRepository(marine)
        for (centro in listOf("Centro Calbuco", "Centro Puerto Montt", "Centro Chiloé")) assertEquals(valor,
            repo.consultar(centro))
        assertNull(repo.consultar("Desconocido"))
        coVerify(exactly = 3) { marine.consultar(any(), any(), any()) }
    }
    @Test fun registroPendienteSinIdentificadorNoSeAprueba() = runTest {
        every { db.dao() } returns faenas
        val pendiente = faena.copy(syncOwner = "supervisor", syncEstado = "PENDIENTE", remotoId = "")
        coEvery { faenas.pendientes("supervisor") } returns listOf(pendiente)
        val repo = SyncRepository(db, mockk<Context>())
        assertTrue(repo.sincronizar("supervisor", api))
        coVerify { faenas.estadoSync(1, "ERROR", "Falta ID remoto") }
        coVerify(exactly = 0) {
            api.crear(any());
            api.cerrar(any(), any())
        }
    }
    @Test fun reconciliacionNoConsultaCatalogoSiNoHayBloqueados() = runTest {
        every { db.dao() } returns faenas
        every { faenas.observarTodos() } returns flowOf(listOf(faena.copy(syncOwner = "otro", syncEstado = "BLOQUEADO"),
                faena.copy(syncOwner = "supervisor", syncEstado = "PENDIENTE")))
        SyncRepository(db, mockk<Context>()).reconciliar("supervisor", api, emptyList())
        coVerify(exactly = 0) { api.buzos() }
    }
}
