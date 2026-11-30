package cl.aquacheck.model

// ARCHIVO: Entidad Room: ficha del buzo con los antecedentes que determinan su habilitación.

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Ficha de un buzo de una empresa contratista. */
@Entity(tableName = "buzos")
data class Buzo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val categoria: CategoriaBuzo,
    val empresa: String,
    val edad: Int,
    val examenVigente: Boolean = true,        // examen preocupacional al día
    val testEsfuerzo: Boolean = false,        // exigido a mayores de 45 años
    val notaEscuela: Int? = null,             // porcentaje de la evaluación de la escuela de buceo
    val restriccion: String = "",
    val imc: Double? = null              // vacío = sin restricciones vigentes
)
