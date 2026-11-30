package cl.aquacheck.model

 

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pasos_ast",
    foreignKeys = [ForeignKey(
        entity = PreChequeo::class,
        parentColumns = ["id"],
        childColumns = ["preChequeoId"],
        onDelete = ForeignKey.CASCADE
        )],
    indices = [Index("preChequeoId")]
)
data class PasoAst(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val preChequeoId: Long,
    val orden: Int,
    val descripcion: String,
    val medidaControl: String,
    @androidx.room.ColumnInfo(defaultValue = "''") val riesgo: String = ""
)
