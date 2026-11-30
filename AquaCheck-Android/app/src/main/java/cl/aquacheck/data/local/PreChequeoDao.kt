package cl.aquacheck.data.local

// ARCHIVO: DAO: consultas y operaciones SQL sobre faenas, buzos participantes, pasos del AST e ítems.

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.model.PasoAst
import cl.aquacheck.model.Participante
import cl.aquacheck.model.PreChequeo
import kotlinx.coroutines.flow.Flow

@Dao
interface PreChequeoDao {

    // region: consultas
    @Query("SELECT * FROM pre_chequeos ORDER BY id DESC")
    fun observarTodos(): Flow<List<PreChequeo>>

    @Query("SELECT * FROM pre_chequeos WHERE id = :id")
    fun observar(id: Long): Flow<PreChequeo?>

    @Query("SELECT * FROM items_chequeo WHERE preChequeoId = :id ORDER BY id")
    fun observarItems(id: Long): Flow<List<ItemChequeo>>

    @Query("SELECT * FROM participantes WHERE preChequeoId = :id ORDER BY id")
    fun observarParticipantes(id: Long): Flow<List<Participante>>

    @Query("SELECT * FROM pasos_ast WHERE preChequeoId = :id ORDER BY orden")
    fun observarPasos(id: Long): Flow<List<PasoAst>>
    // endregion

    @Query("SELECT * FROM pre_chequeos WHERE syncOwner = :owner AND syncEstado IN ('PENDIENTE', 'POST_PENDIENTE') ORDER BY id")
    suspend fun pendientes(owner: String): List<PreChequeo>

    @Query("UPDATE pre_chequeos SET syncEstado=:estado, syncMensaje=:mensaje WHERE id=:id")
    suspend fun estadoSync(id: Long, estado: String, mensaje: String)

    @Query("UPDATE pre_chequeos SET syncEstado=CASE WHEN postCompletado=1 AND cerrado=1 THEN 'POST_PENDIENTE' ELSE 'PENDIENTE' END, syncMensaje='Reintento solicitado' WHERE id=:id AND syncOwner=:owner AND syncEstado='ERROR' AND remotoId<>''")
    suspend fun reintentar(id: Long, owner: String): Int

    @Query("UPDATE pre_chequeos SET remotoId=:uuid, syncOwner=:owner, syncEstado='PENDIENTE', syncMensaje='' WHERE id=:id AND cerrado=0 AND syncEstado IN ('LOCAL','ERROR','BLOQUEADO')")
    suspend fun encolar(id: Long, uuid: String, owner: String): Int

    // region: escritura
    @Insert
    suspend fun insertar(preChequeo: PreChequeo): Long

    @Query("DELETE FROM items_chequeo WHERE preChequeoId = :id")
    suspend fun borrarItems(id: Long)

    @Insert
    suspend fun insertarItem(item: ItemChequeo)

    @Insert
    suspend fun insertarParticipante(participante: Participante): Long

    @Insert
    suspend fun insertarPasos(pasos: List<PasoAst>)

    @Query("DELETE FROM pasos_ast WHERE preChequeoId = :id")
    suspend fun borrarPasos(id: Long)

    @Update
    suspend fun actualizar(preChequeo: PreChequeo)

    @Update
    suspend fun actualizarParticipante(participante: Participante)

    @Update
    suspend fun actualizarParticipantes(participantes: List<Participante>)

    @Query("UPDATE items_chequeo SET estado = :estado WHERE id = :itemId")
    suspend fun actualizarEstado(itemId: Long, estado: EstadoItem)

    @Query("UPDATE items_chequeo SET observacion = :texto WHERE id = :itemId")
    suspend fun actualizarObservacion(itemId: Long, texto: String)

    @Query("UPDATE items_chequeo SET fotoUri = :foto WHERE id = :itemId")
    suspend fun actualizarFoto(itemId: Long, foto: String)

    @Query("DELETE FROM pre_chequeos WHERE id = :id")
    suspend fun eliminar(id: Long)
    // endregion
}
