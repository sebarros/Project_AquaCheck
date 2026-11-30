package cl.aquacheck.util
import cl.aquacheck.model.PreChequeo
object EstadoFaena {
    fun etiqueta(r: PreChequeo): String = when {
        r.postCompletado && r.syncEstado == "SINCRONIZADO" -> if (r.faseOperacion == "FINALIZADA_CON_ALERTAS") "Finalizada con alertas" else "Finalizada"
        r.postCompletado -> "Cierre pendiente de sincronizar"
        r.syncEstado == "RECHAZADA" -> "Rechazada"
        r.syncEstado == "POR_AUTORIZAR" -> "Pendiente de autorización"
        r.syncEstado == "BLOQUEADO" -> "Requiere revisión"
        r.faseOperacion == "EN_EJECUCION" -> "En ejecución"
        r.faseOperacion == "POST_PENDIENTE" -> "Post-chequeo pendiente"
        r.cerrado -> "Autorizada"
        else -> "En preparación"
    }
    fun sincronizacion(r: PreChequeo): String = when(r.syncEstado) {
        "LOCAL" -> "Guardada en el dispositivo"
        "PENDIENTE", "POST_PENDIENTE" -> "Pendiente de envío"
        "SINCRONIZADO", "POR_AUTORIZAR", "BLOQUEADO", "RECHAZADA" -> "Recibida por el servidor"
        "ERROR" -> "Error de sincronización"
        else -> r.syncEstado
    }
}
