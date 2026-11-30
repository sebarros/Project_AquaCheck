package cl.aquacheck.model

 

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "participantes",
    foreignKeys = [ForeignKey(
        entity = PreChequeo::class,
        parentColumns = ["id"],
        childColumns = ["preChequeoId"],
        onDelete = ForeignKey.CASCADE
        )],
    indices = [Index("preChequeoId")]
)
data class Participante(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val preChequeoId: Long,
    val buzoId: Long,
    val nombre: String,
    val categoria: CategoriaBuzo,
    val funcion: FuncionBuzo,

     
    val saludRegistrada: Boolean = false,
    val temperatura: Double? = null,
    val sistolica: Int? = null,
    val diastolica: Int? = null,
    val saturacion: Int? = null,
    val pulso: Int? = null,
    val glicemia: Int? = null,
    val sintomas: Boolean = false,
    val malDescanso: Boolean = false,
    val medicamentos: Boolean = false,  
    val halito: Boolean = false,  

     
    val postRegistrado: Boolean = false,
    val postCondicion: String = "",
    val postSaturacion: Int? = null,
    val postProfundidad: Int? = null,
    val postTiempo: Int? = null,
    val postVelDescenso: Int? = null,
    val postVelAscenso: Int? = null,
    @androidx.room.ColumnInfo(defaultValue = "''") val postRegistrosJson: String = ""
)
