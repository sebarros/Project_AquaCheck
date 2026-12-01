package cl.aquacheck.util

 

import cl.aquacheck.model.Buzo
import cl.aquacheck.model.CategoriaBuzo
import cl.aquacheck.model.Rol
import cl.aquacheck.model.Usuario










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
         
        PlantillaItem(EQUIPO, "Máscara facial con comunicaciones", porBuzo = true),
        PlantillaItem(EQUIPO, "Regulador", critico = true, porBuzo = true),
        PlantillaItem(EQUIPO, "Botella de emergencia", critico = true, porBuzo = true),
        PlantillaItem(EQUIPO, "Arnés de escape rápido", porBuzo = true),
        PlantillaItem(EQUIPO, "Cinturón de lastro con hebilla de escape", porBuzo = true),
        PlantillaItem(EQUIPO, "Umbilical (aire + comunicaciones)", critico = true, porBuzo = true),
        PlantillaItem(EQUIPO, "Profundímetro y reloj de buceo", porBuzo = true),
        PlantillaItem(EQUIPO, "Traje térmico, aletas y cuchillo", porBuzo = true),
        PlantillaItem(EQUIPO, "Dispositivo de seguimiento de la inmersión", porBuzo = true),
         
        PlantillaItem(EQUIPO, "Aletas", critico = true),
        PlantillaItem(EQUIPO, "Dispositivo Census", critico = true),
        PlantillaItem(AIRE, "Maleta de suministro de aire", critico = true),
        PlantillaItem(AIRE, "Filtros del compresor", critico = true),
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
        PlantillaItem("Equipamiento del buzo", "Aletas", true, false),
        PlantillaItem("Equipamiento del buzo", "Dispositivo Census", true, false),
        PlantillaItem("Compresor y suministro de aire", "Maleta de suministro de aire", true, false),
        PlantillaItem("Compresor y suministro de aire", "Filtros del compresor", true, false),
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
     
    val resumido = listOf(
        PlantillaItem(EQUIPO, "Regulador, botella de emergencia y umbilical", true, true),
        PlantillaItem(EQUIPO, "Máscara y comunicaciones, arnés, lastre, traje, cuchillo, profundímetro, reloj, aletas y seguimiento", false, true),
        PlantillaItem(EQUIPO, "Aletas", true),
        PlantillaItem(EQUIPO, "Dispositivo Census", true),
        PlantillaItem(AIRE, "Maleta de suministro de aire", true),
        PlantillaItem(AIRE, "Filtros del compresor", true),
        PlantillaItem(AIRE, "Compresor operativo, filtros Kaeser y ubicación de toma de aire", true),
        PlantillaItem(AIRE, "Filtros de toma de aire, consola y manifold aplicables"),
        PlantillaItem(EMERGENCIA, "Buzo de emergencia disponible y equipado", true),
        PlantillaItem(EMERGENCIA, "Oxígeno de contingencia disponible", true),
        PlantillaItem(ENTORNO, "Señalización, comunicaciones y condiciones del mar verificadas")
    )

    val porRol = listOf(
        PlantillaItem(EQUIPO, "Regulador, botella de emergencia, umbilical y manifold block", true, true),
        PlantillaItem(EQUIPO, "Máscara facial con comunicaciones, arnés y lastre de escape rápido, traje, cuchillo, profundímetro, reloj, aletas y dispositivo de buceo", false, true),
        PlantillaItem(EQUIPO, "Aletas", true),
        PlantillaItem(EQUIPO, "Dispositivo Census", true),
        PlantillaItem(AIRE, "Maleta de suministro de aire", true),
        PlantillaItem(AIRE, "Filtros del compresor", true),
        PlantillaItem(AIRE, "Compresor operativo, filtros Kaeser y ubicación de toma de aire", true),
        PlantillaItem(AIRE, "Filtros tomadores de aire y consola", false),
        PlantillaItem(EMERGENCIA, "Buzo de emergencia disponible y equipado", true),
        PlantillaItem(EMERGENCIA, "Oxígeno de contingencia disponible", true),
        PlantillaItem(ENTORNO, "Señalización, comunicaciones y condiciones del mar verificadas", false)
    )

    val individual = listOf(
        PlantillaItem(EQUIPO, "Regulador", true, true),
        PlantillaItem(EQUIPO, "Botella de emergencia", true, true),
        PlantillaItem(EQUIPO, "Umbilical", true, true),
        PlantillaItem(EQUIPO, "Manifold block", true, true),
        PlantillaItem(EQUIPO, "Máscara facial con comunicaciones", false, true),
        PlantillaItem(EQUIPO, "Arnés de escape rápido", false, true),
        PlantillaItem(EQUIPO, "Cinturón de lastre con hebilla de escape", false, true),
        PlantillaItem(EQUIPO, "Traje térmico", false, true),
        PlantillaItem(EQUIPO, "Cuchillo", false, true),
        PlantillaItem(EQUIPO, "Profundímetro", false, true),
        PlantillaItem(EQUIPO, "Reloj de buceo", false, true),
        PlantillaItem(EQUIPO, "Aletas", true, true),
        PlantillaItem(EQUIPO, "Dispositivo Census", true, true),
        PlantillaItem(AIRE, "Maleta de suministro de aire", true, false),
        PlantillaItem(AIRE, "Filtros del compresor", true, false),
        PlantillaItem(AIRE, "Compresor operativo", true, false),
        PlantillaItem(AIRE, "Filtros Kaeser en buen estado", true, false),
        PlantillaItem(AIRE, "Toma de aire alejada del motor del compresor", true, false),
        PlantillaItem(AIRE, "Filtros de toma de aire del compresor", false, false),
        PlantillaItem(AIRE, "Consola de superficie", false, false),
        PlantillaItem(EMERGENCIA, "Buzo de emergencia disponible", true, false),
        PlantillaItem(EMERGENCIA, "Oxígeno de contingencia disponible", true, false),
        PlantillaItem(ENTORNO, "Señalización visible para embarcaciones", false, false),
        PlantillaItem(ENTORNO, "Comunicaciones probadas", false, false),
        PlantillaItem(ENTORNO, "Condiciones del mar y clima aptas", false, false)
    )

    val compactoV6 = listOf(
        PlantillaItem(EQUIPO, "Regulador", true, true),
        PlantillaItem(EQUIPO, "Botella de emergencia", true, true),
        PlantillaItem(EQUIPO, "Umbilical", true, true),
        PlantillaItem(EQUIPO, "Manifold block", true, true),
        PlantillaItem(EQUIPO, "Aletas", true, true),
        PlantillaItem(EQUIPO, "Dispositivo Census", true, true),
        PlantillaItem(EQUIPO, "Máscara y comunicaciones", false, true),
        PlantillaItem(EQUIPO, "Arnés y lastre de escape", false, true),
        PlantillaItem(EQUIPO, "Instrumentación y seguimiento", false, true),
        PlantillaItem(AIRE, "Maleta de suministro de aire", true, false),
        PlantillaItem(AIRE, "Filtros del compresor", true, false),
        PlantillaItem(AIRE, "Compresor operativo", true, false),
        PlantillaItem(AIRE, "Toma de aire y filtros Kaeser", true, false),
        PlantillaItem(EMERGENCIA, "Buzo de emergencia disponible", true, false),
        PlantillaItem(EMERGENCIA, "Oxígeno de contingencia disponible", true, false),
        PlantillaItem(ENTORNO, "Señalización y comunicaciones probadas", false, false),
        PlantillaItem(ENTORNO, "Condiciones del mar aptas", false, false)
    )

    val tareasResumidas = mapOf(
        "Reparación de red pecera" to "Zona de reparación, recursos y riesgos de la red revisados",
        "Cambio de red lobera" to "Área de cambio, recursos y riesgos de la red revisados",
        "Extracción de mortalidad" to "Sector de extracción, recursos y riesgos de la tarea revisados",
        "Inspección y mantención de estructuras" to "Puntos de inspección, recursos y riesgos de la estructura revisados",
        "Otra faena crítica de buceo" to "Alcance, recursos y riesgos específicos de la tarea revisados"
    )

    fun para(tipo: String, equipoV3: Boolean = false, equipoV4: Boolean = false, equipoV5: Boolean = false, equipoV6: Boolean = false) = (if (equipoV6) compactoV6 else if (equipoV5) individual else if (equipoV4) porRol else if (equipoV3) resumido else compacto) +
    PlantillaItem("Tarea específica", if (equipoV3 || equipoV4 || equipoV5 || equipoV6) tareasResumidas[tipo] ?: tareasResumidas.getValue("Otra faena crítica de buceo") else tareas[tipo] ?: "Verificación específica de la tarea declarada")

    val todas get() = items + compacto + resumido + porRol + individual + compactoV6 + (tareas.values + tareasResumidas.values).map { PlantillaItem("Tarea específica", it) }
}

 
object AstBase {
    val pasosIniciales = listOf(
        "Montar los equipos de buceo en la estructura de trabajo",
        "Probar el sistema de comunicación con el buzo",
        "Ejecutar la tarea bajo el agua",
        "Ascenso y verificación de la condición del buzo"
    )
}

 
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
