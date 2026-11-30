package cl.aquacheck.util

object PlantillasAst {
    fun controles(tipo: String, indice: Int): List<String> = when (indice) {
        0 -> listOf("Alcance y responsables revisados", "Riesgos del área identificados por el equipo")
        1 -> listOf("Controles y evidencias de equipos revisados", "Condiciones de trabajo y permisos comprobados")
        2, 3 -> listOf("Riesgos específicos de ${tipo.ifBlank { "la tarea" }} revisados", "Medidas específicas confirmadas por el responsable")
        else -> listOf("Novedades y cambios registrados", "Responsable de cierre identificado")
    }

    fun riesgo(tipo: String, i: Int): String = when (i) {
        0 -> "Riesgos de coordinación y planificación insuficiente"
        1 -> "Riesgos por condiciones de equipos o entorno no verificadas"
        2, 3 -> "Riesgos específicos de ${tipo.ifBlank { "la tarea" }} pendientes de revisión"
        else -> "Riesgos de omitir novedades en el cierre del registro"
    }
    fun descripciones(tipo: String): List<String> = listOf(
        "Revisar la planificación, el área de trabajo y los recursos asignados",
        "Verificar los equipos y las condiciones previas de la faena",
        when (tipo) {
        "Reparación de red pecera" -> "Identificar y registrar los daños en la red pecera"
        "Cambio de red lobera" -> "Identificar los sectores de la red lobera considerados en el cambio"
        "Extracción de mortalidad" -> "Identificar el sector y los registros de mortalidad"
        "Inspección y mantención de estructuras" -> "Identificar las estructuras y puntos de inspección"
        else -> "Identificar el alcance y los riesgos específicos de la tarea"
        },
        when (tipo) {
        "Reparación de red pecera" -> "Registrar la reparación de la red pecera y las observaciones"
        "Cambio de red lobera" -> "Registrar el cambio de red lobera y las observaciones"
        "Extracción de mortalidad" -> "Registrar la extracción de mortalidad y las observaciones"
        "Inspección y mantención de estructuras" -> "Registrar los hallazgos y trabajos de mantención"
        else -> "Registrar la actividad específica realizada y las observaciones"
        },
        "Registrar el cierre de la tarea y la revisión posterior del equipo"
    )
}
