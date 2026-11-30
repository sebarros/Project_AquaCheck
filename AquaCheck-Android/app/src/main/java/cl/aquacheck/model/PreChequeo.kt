package cl.aquacheck.model

 

import androidx.room.Entity
import androidx.room.PrimaryKey





@Entity(tableName = "pre_chequeos")
data class PreChequeo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,

     
    val centro: String,
    val fecha: String,       
    val hora: String,        
    val buzo: String,        
    val supervisor: String,  
    val empresaBuceo: String = "",
    val supervisorBuceo: String = "",
    val profundidad: Int = 0,            

     
    val tipoFaena: String = "",
    val astEntiende: Boolean = false,
    val astPermisos: Boolean = false,
    val astCompletado: Boolean = false,

     
    val checklistConfirmado: Boolean = false,

     
    val fotoEquipo: String = "",
    val fotoBuzos: String = "",
    val fotoCheck: String = "",

     
    val resultado: Resultado? = null,
    val cerrado: Boolean = false,
    val cierreFecha: String? = null,
    val cierreHora: String? = null,

     
    val postCompletado: Boolean = false,
    val postObservacion: String = "",
    val postFecha: String? = null,
    val postHora: String? = null,
    @androidx.room.ColumnInfo(defaultValue = "''") val remotoId: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''") val syncOwner: String = "",
    @androidx.room.ColumnInfo(defaultValue = "'LOCAL'") val syncEstado: String = "LOCAL",
    @androidx.room.ColumnInfo(defaultValue = "''") val syncMensaje: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''") val asistente: String = "",
    @androidx.room.ColumnInfo(defaultValue = "0") val tiempoPrevisto: Int = 0,
    @androidx.room.ColumnInfo(defaultValue = "''") val tablaReferencia: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''") val referenciaPlan: String = "",
    @androidx.room.ColumnInfo(defaultValue = "0") val planRevisado: Boolean = false,
    @androidx.room.ColumnInfo(defaultValue = "''") val confirmacionesAst: String = "",
    @androidx.room.ColumnInfo(defaultValue = "0") val limiteReferencia: Int = 0,
    @androidx.room.ColumnInfo(defaultValue = "''") val faseOperacion: String = ""
)
