package cl.aquacheck

import android.content.Context
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import cl.aquacheck.data.local.*
import cl.aquacheck.data.remote.*
import cl.aquacheck.data.repository.*
import cl.aquacheck.model.*
import cl.aquacheck.util.Almacenamiento
import cl.aquacheck.util.BitacoraLocal
import cl.aquacheck.util.ChecklistBase
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.*
import org.junit.Assert.*
import retrofit2.Response
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import kotlin.reflect.KSuspendFunction2

/** Prueba la lógica de los repositorios; Room y HTTP son fronteras simuladas. */
class TransaccionesRepositoryTest {
    private val db = mockk<AquaCheckDatabase>()
    private val dao = mockk<PreChequeoDao>(relaxUnitFun = true)
    private val buzos = mockk<BuzoDao>(relaxUnitFun = true)
    private val api = mockk<AquaApi>()
    private val context = mockk<Context>()
    private val r = PreChequeo(id = 1, centro = "Centro", fecha = "01-12-2026", hora = "10:00",
        buzo = "Buzo Uno", supervisor = "Supervisor", empresaBuceo = "Empresa", supervisorBuceo = "Supervisor",
        profundidad = 20, tipoFaena = "Inspección y mantención de estructuras", astEntiende = true,
        astPermisos = true, remotoId = "f-1", syncOwner = "supervisor", syncEstado = "PENDIENTE")
    private val p = Participante(id = 7, preChequeoId = 1, buzoId = 10, nombre = "Buzo Uno",
        categoria = CategoriaBuzo.PROFESIONAL, funcion = FuncionBuzo.OPERATIVO, saludRegistrada = true)
    private val b = Buzo(id = 10, nombre = p.nombre, categoria = p.categoria, empresa = "Empresa", edad = 35, notaEscuela = 90, imc = 24.0)
    private val remotoBuzo = BuzoRemoto(70, p.nombre, "Empresa", "PROFESIONAL", 35, true, true, 90, null, 24.0)
    private val item = ItemChequeo(id = 8, preChequeoId = 1, participanteId = 7, categoria = "Equipo", nombre = "Aletas", critico = true, estado = EstadoItem.CUMPLE)
    private val paso = PasoAst(preChequeoId = 1, orden = 0, descripcion = "Revisión", medidaControl = "Comprobar equipo", riesgo = "Fallo de equipo")
    private val datos = DatosRemotos(2, "Empresa", "Supervisor", 20, r.tipoFaena, true, true,
        listOf(PasoRemoto(paso.descripcion, paso.medidaControl, paso.riesgo)),
        listOf(PersonaRemota(70, "OPERATIVO", true, null, null, null, null, null, null, false, false, false, false)),
        listOf(ItemRemoto(70, "Aletas", "CUMPLE", "", null)))
    private val base = FaenaRemota("f-1", 1, datos, "supervisor", false, null, null, emptyList())
    private val apta = EvaluacionRemota("CUMPLE", true, emptyList())
    private val autorizada = base.copy(version = 2, cerrado = true, evaluacion = apta, cierre = "2026-12-01T10:00:00Z", estadoRevision = "AUTORIZADA")
    private val transaccion: KSuspendFunction2<RoomDatabase, suspend () -> Any?, Any?> = RoomDatabase::withTransaction

    @Before fun preparar() {
        mockkStatic(transaccion)
        coEvery { db.withTransaction<Any?>(any()) } coAnswers { secondArg<suspend () -> Any?>().invoke() }
        every { db.dao() } returns dao
        every { db.buzoDao() } returns buzos
        every { dao.observarParticipantes(1) } returns flowOf(listOf(p))
        every { dao.observarItems(1) } returns flowOf(listOf(item))
        every { dao.observarPasos(1) } returns flowOf(listOf(paso))
        every { dao.observar(1) } returns flowOf(r)
        coEvery { dao.pendientes("supervisor") } returns listOf(r)
        coEvery { api.buzos() } returns listOf(remotoBuzo)
        coEvery { api.centros() } returns listOf(CentroRemoto(2, "Centro"))
    }
    @After fun limpiar() { unmockkStatic(transaccion) }

    @Test fun crearNoAsignaEquiposAlAsistente() = runTest {
        coEvery { dao.insertar(any()) } returns 1L
        coEvery { dao.insertarParticipante(any()) } returnsMany listOf(7L, 9L)
        val guardados = mutableListOf<ItemChequeo>()
        coEvery { dao.insertarItem(capture(guardados)) } just Runs
        val repo = PreChequeoRepository(db)
        assertEquals(1L, repo.crear(r, listOf(b to FuncionBuzo.OPERATIVO, b.copy(id = 11, nombre = "Asistente") to FuncionBuzo.ASISTENTE)))
        assertEquals(ChecklistBase.items.size, guardados.size)
        assertTrue(guardados.all { it.preChequeoId == 1L && it.participanteId != 9L })
        assertEquals(ChecklistBase.items.count { it.porBuzo }, guardados.count { it.participanteId == 7L })
    }
    @Test fun cambioPlantillaPreservaEstadoYFotoCompatible() = runTest {
        val anterior = r.copy(asistente = "Asistente", confirmacionesAst = "EQUIPO_CONFIRMADO_V5")
        val nuevo = anterior.copy(confirmacionesAst = "EQUIPO_CONFIRMADO_V6")
        every { dao.observar(1) } returns flowOf(anterior)
        every { dao.observarItems(1) } returns flowOf(listOf(item.copy(fotoUri = "foto anterior")))
        every { dao.observarParticipantes(1) } returns flowOf(listOf(p, p.copy(id = 9, funcion = FuncionBuzo.ASISTENTE)))
        val guardados = mutableListOf<ItemChequeo>()
        coEvery { dao.insertarItem(capture(guardados)) } just Runs
        PreChequeoRepository(db).guardarAst(nuevo, listOf(paso))
        val conservado = guardados.single { it.nombre == "Aletas" && it.participanteId == 7L }
        assertEquals("foto anterior", conservado.fotoUri)
        assertEquals(EstadoItem.CUMPLE, conservado.estado)
        assertFalse(guardados.any { it.participanteId == 9L })
        coVerify { dao.borrarItems(1); dao.borrarPasos(1); dao.insertarPasos(listOf(paso)); dao.actualizar(nuevo) }
    }
    @Test fun astConfirmadoNoRecreaChecklistYPostPersisteParticipantes() = runTest {
        val anterior = r.copy(asistente = "Asistente", checklistConfirmado = true)
        every { dao.observar(1) } returns flowOf(anterior)
        val nuevo = anterior.copy(confirmacionesAst = "EQUIPO_CONFIRMADO_V6")
        val repo = PreChequeoRepository(db)
        repo.guardarAst(nuevo, listOf(paso))
        repo.guardarPost(nuevo.copy(postCompletado = true), listOf(p.copy(postRegistrado = true)))
        coVerify(exactly = 0) { dao.borrarItems(any()); dao.insertarItem(any()) }
        coVerify { dao.actualizarParticipantes(match { it.single().postRegistrado }); dao.actualizar(match { it.postCompletado }) }
    }
    @Test fun catalogoRemotoActualizaInsertaYElimina() = runTest {
        every { buzos.observarTodos() } returns flowOf(listOf(b, b.copy(id = 11, nombre = "Retirado")))
        coEvery { buzos.insertar(any<Buzo>()) } returns 12L
        coEvery { api.buzos() } returns listOf(remotoBuzo, remotoBuzo.copy(id = 71, nombre = "Nuevo"))
        BuzoRepository(db).refrescar(api)
        coVerify { buzos.eliminar(11); buzos.actualizar(match { it.id == 10L && it.nombre == p.nombre }); buzos.insertar(match<Buzo> { it.id == 0L && it.nombre == "Nuevo" }) }
    }
    @Test fun noEditaFichaQueNoExisteEnServidor() = runTest {
        every { buzos.observarTodos() } returns flowOf(listOf(b))
        coEvery { api.buzos() } returns emptyList()
        try { BuzoRepository(db).guardarRemoto(api, b); fail("No debe sobrescribir") }
        catch (e: IllegalStateException) { assertEquals("Ficha remota no encontrada", e.message) }
        coVerify(exactly = 0) { api.editarBuzo(any(), any()); api.crearBuzo(any()) }
    }
    @Test fun envioNuevoQuedaPendienteDeJefatura() = runTest {
        val pendiente = base.copy(version = 2, evaluacion = apta, estadoRevision = "PENDIENTE_REVISION")
        coEvery { api.faena("f-1") } returnsMany listOf(Response.error<FaenaRemota>(404, "".toResponseBody()), Response.success(pendiente))
        coEvery { api.crear(CrearRemoto("f-1", datos)) } returns base
        coEvery { api.evidencias("f-1") } returns emptyList()
        coEvery { api.cerrar("f-1", CerrarRemoto(1)) } returns Response.success(apta)
        assertTrue(SyncRepository(db, context).sincronizar("supervisor", api))
        coVerify { dao.actualizar(match { it.syncEstado == "POR_AUTORIZAR" && !it.cerrado }); api.crear(CrearRemoto("f-1", datos)) }
    }
    @Test fun sincronizaAutorizacionYaRegistrada() = runTest {
        coEvery { api.faena("f-1") } returns Response.success(autorizada)
        assertTrue(SyncRepository(db, context).sincronizar("supervisor", api))
        coVerify { dao.actualizar(match { it.cerrado && it.syncEstado == "SINCRONIZADO" && it.cierreFecha != null }) }
        coVerify(exactly = 0) { api.cerrar(any(), any()); api.crear(any()) }
    }
    @Test fun respetaRechazoYBloqueoDelServidor() = runTest {
        val repo = SyncRepository(db, context)
        val rechazada = base.copy(evaluacion = apta, estadoRevision = "RECHAZADA")
        val bloqueada = base.copy(evaluacion = EvaluacionRemota("REQUIERE_REVISION", false, listOf("Falta evidencia")))
        coEvery { api.faena("f-1") } returnsMany listOf(Response.success(rechazada), Response.success(bloqueada))
        assertTrue(repo.sincronizar("supervisor", api)); assertTrue(repo.sincronizar("supervisor", api))
        coVerify { dao.actualizar(match { it.syncEstado == "RECHAZADA" && !it.cerrado }); dao.actualizar(match { it.syncEstado == "BLOQUEADO" && it.syncMensaje == "Falta evidencia" }) }
    }
    @Test fun noSobrescribeDatosNiPropietario() = runTest {
        val repo = SyncRepository(db, context)
        coEvery { api.faena("f-1") } returnsMany listOf(Response.success(base.copy(supervisor = "otro")), Response.success(base.copy(datos = datos.copy(profundidad = 21))))
        assertTrue(repo.sincronizar("supervisor", api)); assertTrue(repo.sincronizar("supervisor", api))
        coVerify { dao.estadoSync(1, "ERROR", "Conflicto de responsable"); dao.estadoSync(1, "ERROR", match { it.contains("datos remotos diferentes") }) }
        coVerify(exactly = 0) { api.editar(any(), any()); api.cerrar(any(), any()) }
    }
    @Test fun reintentaErroresTemporalesNoConflictos() = runTest {
        val repo = SyncRepository(db, context)
        for (codigo in listOf(500, 429, 401, 409)) {
            coEvery { api.faena("f-1") } returns Response.error<FaenaRemota>(codigo, "".toResponseBody())
            assertEquals(codigo == 409, repo.sincronizar("supervisor", api))
            coVerify { dao.estadoSync(1, if (codigo == 409) "ERROR" else "PENDIENTE", match { it.startsWith("HTTP $codigo") }) }
        }
        coEvery { api.faena("f-1") } throws IOException("offline")
        assertFalse(repo.sincronizar("supervisor", api))
        coVerify { dao.estadoSync(1, "PENDIENTE", "Pendiente de sincronizar: servidor no disponible") }
    }
    @Test fun evidenciaSeAsociaAlBuzoYNoSeDuplica() = runTest {
        val archivo = File.createTempFile("aqua-evidencia", ".jpg")
        mockkObject(Almacenamiento)
        try {
            archivo.writeBytes(byteArrayOf(1, 2, 3))
            every { Almacenamiento.rutaDe("foto") } returns archivo.absolutePath
            every { dao.observarItems(1) } returns flowOf(listOf(item.copy(fotoUri = "foto")))
            coEvery { api.faena("f-1") } returnsMany listOf(Response.success(base), Response.success(base.copy(evaluacion = apta)))
            coEvery { api.evidencias("f-1") } returns emptyList()
            coEvery { api.foto("f-1", any(), "ALETAS", "Aletas", 70, any()) } answers {
                EvidenciaRemota(secondArg(), "f-1", "ALETAS", "Aletas", "fecha", null, 70)
            }
            coEvery { api.editar("f-1", any()) } answers { base.copy(version = 2, datos = secondArg<ActualizarRemoto>().datos) }
            coEvery { api.cerrar("f-1", CerrarRemoto(2)) } returns Response.success(apta)
            assertTrue(SyncRepository(db, context).sincronizar("supervisor", api))
            coVerify(exactly = 1) { api.foto("f-1", any(), "ALETAS", "Aletas", 70, any()) }
            coVerify { api.editar("f-1", match { it.datos.items.single().evidenciaId?.isNotBlank() == true }) }
        } finally { unmockkObject(Almacenamiento); archivo.delete() }
    }
    @Test fun postSoloSeEnviaConAutorizacionYSeConservanInmersiones() = runTest {
        val post = BitacoraRemota(10, 20, 30, 10, 9, "Sin novedad", "", numero = 1)
        every { dao.observarParticipantes(1) } returns flowOf(listOf(p.copy(postRegistrosJson = BitacoraLocal.guardar(listOf(post)))))
        coEvery { dao.pendientes("supervisor") } returns listOf(r.copy(syncEstado = "POST_PENDIENTE", postCompletado = true))
        val repo = SyncRepository(db, context)
        coEvery { api.faena("f-1") } returns Response.success(base)
        assertTrue(repo.sincronizar("supervisor", api))
        coVerify { dao.estadoSync(1, "ERROR", "No hay aprobación del servidor") }
        coEvery { api.faena("f-1") } returns Response.success(autorizada)
        coEvery { api.post("f-1", any()) } returns autorizada.copy(bitacoras = listOf(post.copy(buzoId = 70)), estadoRevision = "FINALIZADA")
        assertTrue(repo.sincronizar("supervisor", api))
        coVerify { api.post("f-1", match { it.bitacoras.single().buzoId == 70L }); dao.actualizar(match { it.faseOperacion == "FINALIZADA" && it.syncEstado == "SINCRONIZADO" }) }
    }
    @Test fun reconciliacionActualizaEstadoSinDuplicarFaenas() = runTest {
        val local = r.copy(syncEstado = "POR_AUTORIZAR")
        every { dao.observarTodos() } returns flowOf(listOf(local))
        every { dao.observar(1) } returns flowOf(local)
        val repo = SyncRepository(db, context)
        repo.reconciliar("supervisor", api, listOf(autorizada))
        coVerify { dao.actualizarEstado(8, EstadoItem.CUMPLE); dao.actualizarObservacion(8, ""); dao.actualizar(match { it.cerrado && it.syncEstado == "SINCRONIZADO" }) }
        coVerify(exactly = 0) { dao.insertar(any()) }
    }
    @Test fun encoladoYReintentoProgramanRespaldoSoloSiSeGuarda() = runTest {
        every { context.applicationContext } returns context
        mockkObject(SyncTrabajo)
        try {
            every { SyncTrabajo.programar(context) } just Runs
            coEvery { dao.encolar(1, "f-1", "supervisor") } returnsMany listOf(0, 1)
            coEvery { dao.reintentar(1, "supervisor") } returns 1
            val repo = SyncRepository(db, context)
            assertFalse(repo.encolar(r, "supervisor"))
            assertTrue(repo.encolar(r, "supervisor"))
            repo.reintentar(1, "supervisor")
            verify(exactly = 2) { SyncTrabajo.programar(context) }
            coVerify(exactly = 2) { dao.encolar(1, "f-1", "supervisor") }
        } finally { unmockkObject(SyncTrabajo) }
    }
    @Test fun cierreConConflictoConsultaResultadoYNoRepiteCreacion() = runTest {
        val pendiente = base.copy(version = 2, evaluacion = apta)
        coEvery { api.faena("f-1") } returnsMany listOf(Response.success(base), Response.success(pendiente))
        coEvery { api.evidencias("f-1") } returns emptyList()
        coEvery { api.cerrar("f-1", CerrarRemoto(1)) } returns Response.error(409, "".toResponseBody())
        assertTrue(SyncRepository(db, context).sincronizar("supervisor", api))
        coVerify { dao.actualizar(match { it.syncEstado == "POR_AUTORIZAR" }) }
        coVerify(exactly = 0) { api.crear(any()) }
    }
    @Test fun catalogoIncompletoImpideEnvio() = runTest {
        coEvery { api.buzos() } returns emptyList()
        assertTrue(SyncRepository(db, context).sincronizar("supervisor", api))
        coVerify { dao.estadoSync(1, "ERROR", match { it.contains("no está en catálogo") }) }
        coVerify(exactly = 0) { api.crear(any()); api.cerrar(any(), any()) }
    }
    @Test fun reconciliarRechazoYFaltaDeCorrespondencia() = runTest {
        val local = r.copy(syncEstado = "POR_AUTORIZAR")
        every { dao.observarTodos() } returns flowOf(listOf(local))
        every { dao.observar(1) } returns flowOf(local)
        val repo = SyncRepository(db, context)
        repo.reconciliar("supervisor", api, listOf(base.copy(evaluacion = apta, estadoRevision = "RECHAZADA")))
        coVerify { dao.actualizar(match { it.syncEstado == "RECHAZADA" && !it.cerrado }) }
        clearMocks(dao, answers = false, recordedCalls = true)
        repo.reconciliar("supervisor", api, listOf(autorizada.copy(datos = datos.copy(items = emptyList()))))
        coVerify(exactly = 0) { dao.actualizar(any()); dao.actualizarEstado(any(), any()) }
    }
}
