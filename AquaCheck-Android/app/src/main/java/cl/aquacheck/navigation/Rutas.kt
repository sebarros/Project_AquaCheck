package cl.aquacheck.navigation

 

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.navArgument

object Rutas {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val INICIO = "inicio"
    const val HISTORIAL = "historial"
    const val CUENTA = "cuenta"
    const val NUEVO = "nuevo"
    const val AST = "ast/{id}"
    const val CHECKLIST = "checklist/{id}"
    const val SALUD = "salud/{id}"
    const val SALUD_BUZO = "saludBuzo/{id}/{pid}"
    const val BUZOS = "buzos"
    const val BUZO_FORM = "buzo/{id}"
    const val RESULTADO = "resultado/{id}"
    const val CONFIRMACION = "confirmacion/{id}"
    const val DETALLE = "detalle/{id}"
    const val POST = "post/{id}"
    const val NOTIFICACIONES_HOME = "notificaciones_home"
    const val NOTIFICACIONES_REVISION = "notificaciones_revision"

    fun ast(id: Long) = "ast/$id"
    fun checklist(id: Long) = "checklist/$id"
    fun saludBuzo(id: Long, pid: Long) = "saludBuzo/$id/$pid"
    fun buzo(id: Long) = "buzo/$id"
    fun salud(id: Long) = "salud/$id"
    fun resultado(id: Long) = "resultado/$id"
    fun confirmacion(id: Long) = "confirmacion/$id"
    fun detalle(id: Long) = "detalle/$id"
    fun post(id: Long) = "post/$id"
}

internal val argumentoId = listOf(navArgument("id") { type = NavType.LongType })
internal val argumentosSaludBuzo = listOf(
    navArgument("id") { type = NavType.LongType },
    navArgument("pid") { type = NavType.LongType }
)
internal fun NavBackStackEntry.id(): Long = arguments?.getLong("id") ?: 0L
internal fun NavBackStackEntry.pid(): Long = arguments?.getLong("pid") ?: 0L
