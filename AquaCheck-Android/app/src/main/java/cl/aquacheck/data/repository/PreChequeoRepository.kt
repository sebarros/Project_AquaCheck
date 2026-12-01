package cl.aquacheck.data.repository

 

import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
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
        val participantes = buzos.map {
            (buzo, funcion) ->
            val base = Participante(
                preChequeoId = id, buzoId = buzo.id, nombre = buzo.nombre,
                categoria = buzo.categoria, funcion = funcion
            )
            base.copy(id = dao.insertarParticipante(base))
        }
        participantes.filter { it.funcion != FuncionBuzo.ASISTENTE }.forEach {
            p ->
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
        val anterior = if(preChequeo.asistente.isNotBlank()) dao.observar(preChequeo.id).first() else null
        val equipoV3 = preChequeo.confirmacionesAst == "EQUIPO_CONFIRMADO_V3"
        val equipoV4 = preChequeo.confirmacionesAst == "EQUIPO_CONFIRMADO_V4"
        val equipoV5 = preChequeo.confirmacionesAst == "EQUIPO_CONFIRMADO_V5"
        val equipoV6 = preChequeo.confirmacionesAst == "EQUIPO_CONFIRMADO_V6"
        val versionAnterior = anterior?.confirmacionesAst
        if (preChequeo.asistente.isNotBlank() &&
            (anterior?.tipoFaena != preChequeo.tipoFaena || preChequeo.confirmacionesAst != versionAnterior) &&
            anterior?.checklistConfirmado != true) {
            val existentes = dao.observarItems(preChequeo.id).first()
            val personas = dao.observarParticipantes(preChequeo.id).first()
            dao.borrarItems(preChequeo.id)
            for(t in ChecklistBase.para(preChequeo.tipoFaena, equipoV3, equipoV4, equipoV5, equipoV6)) {
                for(pid in if(t.porBuzo) personas.filter { it.funcion != FuncionBuzo.ASISTENTE }.map { it.id } else listOf<Long?>(null)) {
                    val previo = existentes.firstOrNull { it.nombre == t.nombre && it.participanteId == pid }
                    dao.insertarItem(previo?.copy(id=0) ?: ItemChequeo(preChequeoId=preChequeo.id,participanteId=pid,categoria=t.categoria,nombre=t.nombre,critico=t.critico))
                }
            }
        }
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
