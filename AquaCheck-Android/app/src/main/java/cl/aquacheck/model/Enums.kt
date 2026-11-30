package cl.aquacheck.model

 

 
enum class EstadoItem(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    CUMPLE("Cumple"),
    OBSERVADO("Observaciones"),
    NO_CUMPLE("No cumple"),
    NO_APLICA("No aplica")    
}

 
enum class Resultado(val etiqueta: String, val indicacion: String) {
    CUMPLE("Apto para la faena", "Evaluación favorable según los criterios configurados. No sustituye la autorización marítima ni profesional."),
    OBSERVADO("Pendiente de revisión", "Pendiente de revisión de las observaciones; no representa autorización."),
    REQUIERE_REVISION("No apto", "Suspender la faena hasta resolver los puntos críticos.")
}

 
enum class NivelSalud(val etiqueta: String) {
    OK("Normal"),
    ALERTA("Atención"),
    CRITICO("Crítico")
}

enum class Rol(val etiqueta: String) {
    SUPERVISOR("Supervisor de buceo"),
    JEFE_CENTRO("Jefe de centro"),
    ADMIN("Administrador web")
}

 
enum class CategoriaBuzo(val etiqueta: String, val profundidadMax: Int) {
    BASICO("Básico", 20),
    INTERMEDIO("Intermedio", 36),
    PROFESIONAL("Profesional", 40)
}

 
enum class FuncionBuzo(val etiqueta: String) {
    ASISTENTE("Asistente de buceo"),
    OPERATIVO("Buzo operativo"),
    EMERGENCIA("Buzo de emergencia")
}

 
enum class SlotEvidencia(val etiqueta: String, val descripcion: String) {
    EQUIPO("Equipo de buceo", "Fotografía del equipo completo: maletas, compresor y filtros."),
    BUZOS("Buzos equipados", "El buzo operativo y el buzo de emergencia, equipados y listos."),
    CHECK("Check pre-buceo firmado", "Fotografía del documento DPR-24 firmado por el supervisor de buceo.")
}
