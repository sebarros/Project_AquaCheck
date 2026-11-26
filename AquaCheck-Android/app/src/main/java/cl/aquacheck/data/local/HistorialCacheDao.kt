package cl.aquacheck.data.local

import androidx.room.*

@Entity(tableName = "historial_cache", primaryKeys = ["ambito", "clave"])
data class HistorialCache(val ambito: String, val clave: String, val json: String, val actualizado: Long)

@Dao
interface HistorialCacheDao {
    @Query("SELECT * FROM historial_cache WHERE ambito=:ambito AND clave=:clave")
    suspend fun obtener(ambito: String, clave: String): HistorialCache?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(registro: HistorialCache)
    @Query("DELETE FROM historial_cache WHERE ambito=:ambito")
    suspend fun limpiar(ambito: String)
    @Query("DELETE FROM historial_cache WHERE ambito=:ambito AND clave=:clave")
    suspend fun eliminar(ambito: String, clave: String)
}
