package cl.aquacheck.util

object PlanInmersion {
    const val FUENTE = "https://www.directemar.cl/directemar/site/docs/20191011/20191011095847/circular_a_42_002_actualizada_feb_2022.pdf"
    const val REFERENCIA = "A-42/002; aire, nivel del mar, sin inmersiones previas declaradas en 24 h; revisión profesional requerida."
    private val americana = listOf(15 to 1102, 18 to 371, 21 to 232, 24 to 163, 27 to 125, 30 to 92, 33 to 74, 36 to 63, 42 to 48, 48 to 39, 54 to 33, 60 to 25, 66 to 20, 72 to 15, 78 to 12, 84 to 10)
    private val espanola = listOf(21 to 310, 24 to 200, 30 to 100, 36 to 60, 42 to 50, 48 to 40, 54 to 30, 60 to 25, 66 to 20, 72 to 15, 78 to 10, 84 to 10)
    fun limite(profundidad: Int?, tabla: String): Int? {
        if (profundidad == null || profundidad !in 1..40) return null
        val filas = when (tabla) {
            "AMERICANA" -> if (profundidad <= 6) return null else americana
            "ESPANOLA" -> if (profundidad <= 9) return null else espanola
            else -> return null
        }
        return filas.firstOrNull { profundidad * 2 <= it.first }?.second
    }
    fun desviaciones(profundidad: Int?, tiempo: Int?, tabla: String, prevista: Int, tiempoPrevisto: Int, descenso: Int?, ascenso: Int?, sucesiva: Boolean): List<String> = buildList {
        if (profundidad == null || tiempo == null) return@buildList
        val limite = limite(profundidad, tabla)
        if (limite == null) add("Fuera del alcance de la referencia automática: requiere revisión profesional")
        else if (tiempo > limite) add("Tiempo sobre el límite tabulado sin descompresión")
        if (profundidad > prevista) add("Profundidad superior al plan")
        if (tiempo > tiempoPrevisto) add("Tiempo superior al plan")
        if (descenso != null && descenso > 24) add("Descenso superior a la referencia de 24 m/min")
        if (ascenso != null && ascenso != 9) add("Ascenso distinto de la referencia nominal de 9 m/min: revisar perfil")
        if (sucesiva) add("Inmersión adicional: requiere revisión de nitrógeno residual e intervalo en superficie")
    }
}
