package cl.aquacheck.util

// ARCHIVO: Plantilla del checklist TPR-24, del AST y catálogos de la operación (centros, empresas, buzos, usuarios).

import cl.aquacheck.model.Buzo
import cl.aquacheck.model.CategoriaBuzo
import cl.aquacheck.model.Rol
import cl.aquacheck.model.Usuario

/**
* Un ítem de la plantilla del checklist (equipo de buceo intermedio, hasta 36 m).
*
* Criterio de "crítico": si el ítem falla, la inmersión NO puede comenzar porque el buzo pierde el suministro de
* aire respirable (o su calidad) o la capacidad de ser rescatado. Una falla en los demás ítems se informa como
* observación, pero no bloquea la faena. Los ítems críticos se definen aquí, en un solo lugar.
*
* [porBuzo]: el ítem se evalúa una vez por cada buzo de la faena (equipo personal); si no, es común.
*/
data class PlantillaItem(
    val categoria: String,
    val nombre: String,
    val critico: Boolean = false,
    val porBuzo: Boolean = false
)

object ChecklistBase {
    private const val EQUIPO = "Equipamiento del buzo"
    private const val AIRE = "Compresor y suministro de aire"
    private const val EMERGENCIA = "Emergencia"
    private const val ENTORNO = "Entorno y señalización"

    val items = listOf(
        // Equipo personal: se revisa para cada buzo (operativo y de emergencia)
        PlantillaItem(EQUIPO, "Máscara facial con comunicaciones", porBuzo = true),
        PlantillaItem(EQUIPO, "Regulador", critico = true, porBuzo = true),
        PlantillaItem(EQUIPO, "Botella de emergencia", critico = true, porBuzo = true),
        PlantillaItem(EQUIPO, "Arnés de escape rápido", porBuzo = true),
        PlantillaItem(EQUIPO, "Cinturón de lastro con hebilla de escape", porBuzo = true),
        PlantillaItem(EQUIPO, "Umbilical (aire + comunicaciones)", critico = true, porBuzo = true),
        PlantillaItem(EQUIPO, "Profundímetro y reloj de buceo", porBuzo = true),
        PlantillaItem(EQUIPO, "Traje térmico, aletas y cuchillo", porBuzo = true),
        PlantillaItem(EQUIPO, "Dispositivo de seguimiento de la inmersión", porBuzo = true),
        // Equipo y condiciones comunes de la faena
        PlantillaItem(EQUIPO, "Aletas (evidencia)", critico = true),
        PlantillaItem(EQUIPO, "Dispositivo Census (evidencia)", critico = true),
        PlantillaItem(AIRE, "Maleta de suministro de aire (evidencia)", critico = true),
        PlantillaItem(AIRE, "Filtros del compresor (evidencia)", critico = true),
        PlantillaItem(AIRE, "Compresor operativo", critico = true),
        PlantillaItem(AIRE, "Filtros Kaeser en buen estado", critico = true),
        PlantillaItem(AIRE, "Toma de aire alejada del motor del compresor", critico = true),
        PlantillaItem(AIRE, "Filtros de toma de aire del compresor"),
        PlantillaItem(AIRE, "Consola / manifold"),
        PlantillaItem(EMERGENCIA, "Buzo de emergencia disponible y equipado", critico = true),
        PlantillaItem(EMERGENCIA, "Oxígeno de contingencia disponible", critico = true),
        PlantillaItem(ENTORNO, "Señalización visible para embarcaciones"),
        PlantillaItem(ENTORNO, "Comunicaciones probadas"),
        PlantillaItem(ENTORNO, "Condiciones del mar y clima aptas")
    )
    val compacto = listOf(
        PlantillaItem("Equipamiento del buzo", "Máscara facial, comunicaciones, arnés y lastre", false, true),
        PlantillaItem("Equipamiento del buzo", "Regulador", true, true),
        PlantillaItem("Equipamiento del buzo", "Botella de emergencia", true, true),
        PlantillaItem("Equipamiento del buzo", "Umbilical (aire + comunicaciones)", true, true),
        PlantillaItem("Equipamiento del buzo", "Profundímetro, reloj, traje térmico, aletas, cuchillo y seguimiento", false, true),
        PlantillaItem("Equipamiento del buzo", "Aletas (evidencia)", true, false),
        PlantillaItem("Equipamiento del buzo", "Dispositivo Census (evidencia)", true, false),
        PlantillaItem("Compresor y suministro de aire", "Maleta de suministro de aire (evidencia)", true, false),
        PlantillaItem("Compresor y suministro de aire", "Filtros del compresor (evidencia)", true, false),
        PlantillaItem("Compresor y suministro de aire", "Compresor operativo", true, false),
        PlantillaItem("Compresor y suministro de aire", "Filtros Kaeser en buen estado", true, false),
        PlantillaItem("Compresor y suministro de aire", "Toma de aire alejada del motor del compresor", true, false),
        PlantillaItem("Compresor y suministro de aire", "Filtros de toma de aire, consola y manifold aplicables", false, false),
        PlantillaItem("Emergencia", "Buzo de emergencia disponible y equipado", true, false),
        PlantillaItem("Emergencia", "Oxígeno de contingencia disponible", true, false),
        PlantillaItem("Entorno y señalización", "Señalización, comunicaciones y condiciones del mar verificadas", false, false)
    )
    val tareas = mapOf(
        "Reparación de red pecera" to "Verificación específica de reparación de red pecera",
        "Cambio de red lobera" to "Verificación específica de cambio de red lobera",
        "Extracción de mortalidad" to "Verificación específica de extracción de mortalidad",
        "Inspección y mantención de estructuras" to "Verificación específica de inspección y mantención",
        "Otra faena crítica de buceo" to "Verificación específica de la tarea declarada"
    )
    // V3: grupos relacionados. Cumple únicamente si todos los elementos del grupo cumplen.
    val resumido = listOf(
        PlantillaItem(EQUIPO, "Regulador, botella de emergencia y umbilical", true, true),
        PlantillaItem(EQUIPO, "Máscara y comunicaciones, arnés, lastre, traje, cuchillo, profundímetro, reloj, aletas y seguimiento", false, true),
        PlantillaItem(EQUIPO, "Aletas (evidencia)", true),
        PlantillaItem(EQUIPO, "Dispositivo Census (evidencia)", true),
        PlantillaItem(AIRE, "Maleta de suministro de aire (evidencia)", true),
        PlantillaItem(AIRE, "Filtros del compresor (evidencia)", true),
        PlantillaItem(AIRE, "Compresor operativo, filtros Kaeser y ubicación de toma de aire", true),
        PlantillaItem(AIRE, "Filtros de toma de aire, consola y manifold aplicables"),
        PlantillaItem(EMERGENCIA, "Buzo de emergencia disponible y equipado", true),
        PlantillaItem(EMERGENCIA, "Oxígeno de contingencia disponible", true),
        PlantillaItem(ENTORNO, "Señalización, comunicaciones y condiciones del mar verificadas")
    )

    val tareasResumidas = mapOf(
        "Reparación de red pecera" to "Zona de reparación, recursos y riesgos de la red revisados",
        "Cambio de red lobera" to "Área de cambio, recursos y riesgos de la red revisados",
        "Extracción de mortalidad" to "Sector de extracción, recursos y riesgos de la tarea revisados",
        "Inspección y mantención de estructuras" to "Puntos de inspección, recursos y riesgos de la estructura revisados",
        "Otra faena crítica de buceo" to "Alcance, recursos y riesgos específicos de la tarea revisados"
    )

    fun para(tipo: String, equipoV3: Boolean = false) = (if (equipoV3) resumido else compacto) +
    PlantillaItem("Tarea específica", if (equipoV3) tareasResumidas[tipo] ?: tareasResumidas.getValue("Otra faena crítica de buceo") else tareas[tipo] ?: "Verificación específica de la tarea declarada")

    val todas get() = items + compacto + resumido + (tareas.values + tareasResumidas.values).map { PlantillaItem("Tarea específica", it) }
}

/** Pasos sugeridos para iniciar el AST; el responsable los ajusta a la tarea real. */
object AstBase {
    val pasosIniciales = listOf(
        "Montar los equipos de buceo en la estructura de trabajo",
        "Probar el sistema de comunicación con el buzo",
        "Ejecutar la tarea bajo el agua",
        "Ascenso y verificación de la condición del buzo"
    )
}

/** Catálogos de la operación. En producción vendrían de un servicio central; aquí se cargan localmente. */
object Catalogos {
    val centros = listOf("Centro Calbuco", "Centro Puerto Montt", "Centro Chiloé")

    val empresasBuceo = listOf("Buceo Austral Ltda.", "Servicios Submarinos del Sur", "Marítima Seno Reloncaví")

    val tiposFaena = listOf(
        "Reparación de red pecera",
        "Cambio de red lobera",
        "Extracción de mortalidad",
        "Inspección y mantención de estructuras",
        "Otra faena crítica de buceo"
    )

    /** Fichas iniciales de buzos (se cargan una sola vez). Incluyen casos no habilitados para probar las restricciones. */
    val buzosIniciales = listOf(
        Buzo(nombre = "Marcelo Andrade", categoria = CategoriaBuzo.INTERMEDIO, empresa = empresasBuceo[0], edad = 34, notaEscuela = 92),
        Buzo(nombre = "Cristian Oyarzún", categoria = CategoriaBuzo.INTERMEDIO, empresa = empresasBuceo[0], edad = 41, notaEscuela = 85),
        Buzo(nombre = "Pablo Vargas", categoria = CategoriaBuzo.BASICO, empresa = empresasBuceo[0], edad = 27, notaEscuela = 78),
        Buzo(nombre = "Jorge Almonacid", categoria = CategoriaBuzo.PROFESIONAL, empresa = empresasBuceo[1], edad = 48, testEsfuerzo = true, notaEscuela = 97),
        Buzo(nombre = "Felipe Navarro", categoria = CategoriaBuzo.INTERMEDIO, empresa = empresasBuceo[1], edad = 52, notaEscuela = 80),
        Buzo(nombre = "Sebastián Cárdenas", categoria = CategoriaBuzo.INTERMEDIO, empresa = empresasBuceo[1], edad = 30, examenVigente = false, notaEscuela = 88),
        Buzo(nombre = "Diego Mansilla", categoria = CategoriaBuzo.BASICO, empresa = empresasBuceo[2], edad = 24, notaEscuela = 60),
        Buzo(nombre = "Raúl Ñancupil", categoria = CategoriaBuzo.INTERMEDIO, empresa = empresasBuceo[2], edad = 38, notaEscuela = 90, restriccion = "Suspendido por hálito alcohólico")
    )
}
