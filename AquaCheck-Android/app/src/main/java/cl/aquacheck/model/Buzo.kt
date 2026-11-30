package cl.aquacheck.model

 

import androidx.room.Entity
import androidx.room.PrimaryKey

 
@Entity(tableName = "buzos")
data class Buzo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val categoria: CategoriaBuzo,
    val empresa: String,
    val edad: Int,
    val examenVigente: Boolean = true,         
    val testEsfuerzo: Boolean = false,         
    val notaEscuela: Int? = null,              
    val restriccion: String = "",
    val imc: Double? = null               
)
