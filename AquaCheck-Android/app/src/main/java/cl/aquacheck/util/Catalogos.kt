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
