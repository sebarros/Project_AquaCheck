package cl.aquacheck.model

// ARCHIVO: Entidad Room: registro de una faena (datos, AST, evidencias generales, resultado y post-chequeo).

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Una faena de buceo. Un solo registro guarda el proceso completo; los buzos, los pasos del AST y los ítems
 * del checklist viven en tablas relacionadas.
 */
@Entity(tableName = "pre_chequeos")
data class PreChequeo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,

    // Datos de la faena (fecha y hora se toman automáticamente al crear el registro)
    val centro: String,
    val fecha: String,      // dd-MM-aaaa
    val hora: String,       // HH:mm
    val buzo: String,       // nombres de los buzos de la faena: se usa en listas y búsquedas
    val supervisor: String, // responsable que registra la faena
    val empresaBuceo: String = "",
    val supervisorBuceo: String = "",
    val profundidad: Int = 0,           // profundidad máxima prevista, en metros

    // Análisis Seguro del Trabajo
    val tipoFaena: String = "",
    val astEntiende: Boolean = false,
    val astPermisos: Boolean = false,
    val astCompletado: Boolean = false,

    // Checklist TPR-24: al avanzar a la salud de los buzos queda registrado y ya no se puede modificar
    val checklistConfirmado: Boolean = false,

    // Evidencia fotográfica general (solo cámara)
    val fotoEquipo: String = "",
    val fotoBuzos: String = "",
    val fotoCheck: String = "",

    // Cierre del pre-chequeo
    val resultado: Resultado? = null,
    val cerrado: Boolean = false,
    val cierreFecha: String? = null,
    val cierreHora: String? = null,

    // Post-chequeo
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
    @androidx.room.ColumnInfo(defaultValue = "0") val limiteReferencia: Int = 0
)
