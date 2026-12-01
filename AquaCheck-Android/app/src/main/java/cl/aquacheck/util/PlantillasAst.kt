package cl.aquacheck.util

object PlantillasAst {
    fun controles(tipo: String, indice: Int): List<String> = when (indice) {
        0 -> listOf(
            "Responsables y roles definidos",
            "Área de trabajo y acceso revisados",
            "Recursos disponibles confirmados"
        )
        1 -> listOf(
            "Equipos críticos inspeccionados",
            "Condiciones del mar y comunicaciones verificadas",
            "Plan de emergencia disponible"
        )
        2 -> when (tipo) {
            "Reparación de red pecera" -> listOf("Daño identificado", "Zona aislada", "Herramientas y materiales preparados")
            "Cambio de red lobera" -> listOf("Secuencia de cambio definida", "Puntos de anclaje revisados", "Izaje y maniobras coordinadas")
            "Extracción de mortalidad" -> listOf("Sector delimitado", "Contenedores y retiro coordinados", "Riesgo biológico controlado")
            "Inspección y mantención de estructuras" -> listOf("Puntos de inspección definidos", "Herramientas de mantención preparadas", "Elementos estructurales identificados")
            else -> listOf("Alcance de la tarea definido", "Herramientas revisadas", "Riesgos específicos identificados")
        }
        3 -> listOf(
            "Comunicación superficie-buzo confirmada",
            "Controles operacionales activos",
            "Desviaciones registradas oportunamente"
        )
        else -> listOf(
            "Cierre del trabajo coordinado",
            "Novedades informadas al equipo",
            "Condición posterior verificada"
        )
    }

    fun riesgos(tipo: String, indice: Int): List<String> = when (indice) {
        0 -> listOf(
            "Coordinación insuficiente del equipo",
            "Asignación incompleta de responsables",
            "Acceso o área de trabajo no controlados"
        )
        1 -> listOf(
            "Equipos críticos sin revisar",
            "Condiciones del entorno adversas",
            "Respuesta de emergencia insuficiente"
        )
        2 -> when (tipo) {
            "Reparación de red pecera" -> listOf("Cortes o atrapamiento en la red", "Visibilidad reducida en el sector", "Interferencia con la estructura")
            "Cambio de red lobera" -> listOf("Tensión en líneas o anclajes", "Golpes por maniobras", "Descoordinación en el cambio")
            "Extracción de mortalidad" -> listOf("Exposición a residuos biológicos", "Sobreesfuerzo en manipulación", "Visibilidad reducida")
            "Inspección y mantención de estructuras" -> listOf("Golpes o atrapamiento", "Desprendimiento de elementos", "Herramientas inadecuadas")
            else -> listOf("Riesgos específicos no evaluados", "Interferencia operativa", "Falta de control en la tarea")
        }
        3 -> listOf(
            "Pérdida de comunicación",
            "Desviación del procedimiento",
            "Reacción tardía ante una anomalía"
        )
        else -> listOf(
            "Cierre incompleto de la actividad",
            "Novedades no informadas",
            "Condición posterior no verificada"
        )
    }

    fun descripciones(tipo: String): List<String> = listOf(
        "Planificar la tarea y confirmar roles del equipo",
        "Verificar equipos y condiciones previas de la faena",
        when (tipo) {
            "Reparación de red pecera" -> "Preparar la reparación de la red pecera"
            "Cambio de red lobera" -> "Preparar el cambio de red lobera"
            "Extracción de mortalidad" -> "Preparar la extracción de mortalidad"
            "Inspección y mantención de estructuras" -> "Preparar la inspección y mantención de estructuras"
            else -> "Preparar la ejecución de la tarea específica"
        },
        "Ejecutar la faena manteniendo los controles operacionales",
        "Cerrar la actividad e informar novedades"
    )
}
