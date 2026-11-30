package cl.aquacheck.data.repository

 

import androidx.room.withTransaction
import cl.aquacheck.data.local.AquaCheckDatabase
import cl.aquacheck.model.Buzo
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.FuncionBuzo
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.model.PasoAst
import cl.aquacheck.model.Participante
import cl.aquacheck.model.PreChequeo
import cl.aquacheck.util.ChecklistBase

 
class PreChequeoRepository(private val db: AquaCheckDatabase) {

    private val dao = db.dao()

    fun todos() = dao.observarTodos()
    fun registro(id: Long) = dao.observar(id)
    fun items(id: Long) = dao.observarItems(id)
    fun participantes(id: Long) = dao.observarParticipantes(id)
    fun pasos(id: Long) = dao.observarPasos(id)

     



    suspend fun crear(preChequeo: PreChequeo, buzos: List<Pair<Buzo, FuncionBuzo>>): Long = db.withTransaction {
        val id = dao.insertar(preChequeo)
        val participantes = buzos.map { (buzo, funcion) ->
            val base = Participante(
                preChequeoId = id, buzoId = buzo.id, nombre = buzo.nombre,
                categoria = buzo.categoria, funcion = funcion
            )
            base.copy(id = dao.insertarParticipante(base))
        }
        participantes.forEach { p ->
            ChecklistBase.items.filter { it.porBuzo }.forEach {
                dao.insertarItem(ItemChequeo(preChequeoId = id, participanteId = p.id, categoria = it.categoria, nombre = it.nombre, critico = it.critico))
            }
        }
        ChecklistBase.items.filter { !it.porBuzo }.forEach {
            dao.insertarItem(ItemChequeo(preChequeoId = id, categoria = it.categoria, nombre = it.nombre, critico = it.critico))
        }
        id
    }

     
    suspend fun guardarAst(preChequeo: PreChequeo, pasos: List<PasoAst>) = db.withTransaction {
        dao.borrarPasos(preChequeo.id)
        dao.insertarPasos(pasos)
        dao.actualizar(preChequeo)
    }

     
    suspend fun guardarPost(preChequeo: PreChequeo, participantes: List<Participante>) = db.withTransaction {
        dao.actualizarParticipantes(participantes)
        dao.actualizar(preChequeo)
    }

    suspend fun actualizar(preChequeo: PreChequeo) = dao.actualizar(preChequeo)
    suspend fun actualizarParticipante(participante: Participante) = dao.actualizarParticipante(participante)
    suspend fun actualizarEstado(itemId: Long, estado: EstadoItem) = dao.actualizarEstado(itemId, estado)
    suspend fun actualizarObservacion(itemId: Long, texto: String) = dao.actualizarObservacion(itemId, texto)
    suspend fun actualizarFoto(itemId: Long, foto: String) = dao.actualizarFoto(itemId, foto)
    suspend fun eliminar(id: Long) = dao.eliminar(id)
}
