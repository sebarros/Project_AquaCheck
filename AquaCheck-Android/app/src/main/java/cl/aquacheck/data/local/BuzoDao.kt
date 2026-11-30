package cl.aquacheck.data.local

// ARCHIVO: DAO de las fichas de buzos.

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import cl.aquacheck.model.Buzo
import kotlinx.coroutines.flow.Flow

@Dao
interface BuzoDao {
    @Query("SELECT * FROM buzos ORDER BY nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<Buzo>>

    @Query("SELECT COUNT(*) FROM buzos")
    suspend fun contar(): Int

    @Insert
    suspend fun insertar(buzo: Buzo): Long

    @Insert
    suspend fun insertar(buzos: List<Buzo>)

    @Query("DELETE FROM buzos WHERE id = :id")
    suspend fun eliminar(id: Long)

    @Update
    suspend fun actualizar(buzo: Buzo)
}
