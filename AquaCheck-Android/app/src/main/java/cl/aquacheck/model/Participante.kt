package cl.aquacheck.model

// ARCHIVO: Entidad Room: un buzo dentro de una faena, con su evaluación de salud y su registro post-inmersión.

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

    // Salud previa a la inmersión
    val saludRegistrada: Boolean = false,
    val temperatura: Double? = null,
    val sistolica: Int? = null,
    val diastolica: Int? = null,
    val saturacion: Int? = null,
    val pulso: Int? = null,
    val glicemia: Int? = null,
    val sintomas: Boolean = false,
    val malDescanso: Boolean = false,
    val medicamentos: Boolean = false,       // alcohol o medicamentos recientes (autoinforme)
    val halito: Boolean = false,             // hálito alcohólico o consumo de sustancias (observado)

    // Post-chequeo: datos del dispositivo de seguimiento de la inmersión
    val postRegistrado: Boolean = false,
    val postCondicion: String = "",
    val postSaturacion: Int? = null,
    val postProfundidad: Int? = null,
    val postTiempo: Int? = null,
    val postVelDescenso: Int? = null,
    val postVelAscenso: Int? = null
)
