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

    fun controlesPropuestos(tipo: String, indice: Int, riesgo: String): List<String> {
        val posicion = riesgos(tipo, indice).indexOf(riesgo)
        if (posicion < 0) return emptyList()
        val base = controles(tipo, indice)
        val especifico = when (indice) {
            0 -> listOf("Coordinar la secuencia de trabajo antes de iniciar", "Asignar responsabilidades y confirmar su comprensión", "Revisar accesos y delimitar el área de trabajo")[posicion]
            1 -> listOf("No iniciar hasta resolver deficiencias críticas", "Evaluar las condiciones reales y suspender si no son aptas", "Confirmar recursos y procedimiento de emergencia")[posicion]
            2 -> when (tipo) {
                "Reparación de red pecera" -> listOf("Evaluar los puntos de atrapamiento y contacto antes de intervenir", "Revisar la visibilidad efectiva y suspender si es insuficiente", "Coordinar las actividades que interfieren con la reparación")[posicion]
                "Cambio de red lobera" -> listOf("Revisar las cargas y tensiones de las líneas con el responsable", "Coordinar maniobras y mantener separación de elementos en movimiento", "Confirmar la secuencia de maniobras con el equipo")[posicion]
                "Extracción de mortalidad" -> listOf("Revisar medidas de protección y manejo de residuos", "Evaluar cargas y medios de manipulación", "Revisar visibilidad y delimitación del sector")[posicion]
                "Inspección y mantención de estructuras" -> listOf("Identificar zonas de contacto y atrapamiento", "Inspeccionar riesgos de caída o desprendimiento de elementos", "Verificar idoneidad de herramientas para la tarea")[posicion]
                else -> listOf("Evaluar los peligros específicos con el responsable", "Coordinar actividades concurrentes antes de iniciar", "Definir controles específicos con el equipo")[posicion]
            }
            3 -> listOf("Comprobar el procedimiento ante pérdida de comunicación", "Detener y reevaluar ante una desviación no prevista", "Revisar el procedimiento de respuesta a anomalías")[posicion]
            else -> listOf("Comprobar el cierre completo de la tarea", "Comunicar novedades a los responsables", "Registrar y revisar la condición posterior")[posicion]
        }
        return (base + especifico).distinct()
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
