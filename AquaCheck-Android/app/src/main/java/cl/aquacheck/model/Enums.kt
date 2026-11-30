package cl.aquacheck.model

// ARCHIVO: Enumeraciones del dominio: estado de ítem, resultado de la faena, nivel de salud, rol y buzos.

/** Estado de cada ítem del checklist. PENDIENTE = aún no evaluado. */
enum class EstadoItem(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    CUMPLE("Cumple"),
    OBSERVADO("Observaciones"),
    NO_CUMPLE("No cumple"),
    NO_APLICA("No aplica")   // ya no se ofrece en la UI; se mantiene para no romper registros antiguos
}

/** Resultado de la faena: semáforo verde / amarillo / rojo. */
enum class Resultado(val etiqueta: String, val indicacion: String) {
    CUMPLE("Apto para la faena", "Evaluación favorable según los criterios configurados. No sustituye la autorización marítima ni profesional."),
    OBSERVADO("Pendiente de revisión", "Pendiente de revisión de las observaciones; no representa autorización."),
    REQUIERE_REVISION("No apto", "Suspender la faena hasta resolver los puntos críticos.")
}

/** Nivel de los parámetros de salud de un buzo. */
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

/** Matrícula del buzo y profundidad máxima a la que puede operar. */
enum class CategoriaBuzo(val etiqueta: String, val profundidadMax: Int) {
    BASICO("Básico", 20),
    INTERMEDIO("Intermedio", 36),
    PROFESIONAL("Profesional", 40)
}

/** Función del buzo en una faena: cada faena exige un buzo operativo y otro de emergencia equipado. */
enum class FuncionBuzo(val etiqueta: String) {
    OPERATIVO("Buzo operativo"),
    EMERGENCIA("Buzo de emergencia")
}

/** Evidencia fotográfica general de la faena (además de las fotos de los ítems). */
enum class SlotEvidencia(val etiqueta: String, val descripcion: String) {
    EQUIPO("Equipo de buceo", "Fotografía del equipo completo: maletas, compresor y filtros."),
    BUZOS("Buzos equipados", "El buzo operativo y el buzo de emergencia, equipados y listos."),
    CHECK("Check pre-buceo firmado", "Fotografía del documento TPR-24 firmado por el supervisor de buceo.")
}
