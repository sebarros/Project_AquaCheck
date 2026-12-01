package cl.aquacheck.util

import cl.aquacheck.model.ItemChequeo

/** Agrupación de presentación: conserva cada ID, participante, estado y evidencia original. */
data class GrupoChecklist(val categoria: String, val nombre: String, val items: List<ItemChequeo>) {
    val clave: Long get() = items.first().id
    val personal: Boolean get() = items.first().participanteId != null
    val critico: Boolean get() = items.any { it.critico }
}

private data class ClaveEquipo(val categoria: String, val nombre: String, val generalId: Long?)

fun agruparChecklist(items: List<ItemChequeo>): List<GrupoChecklist> =
    items.groupBy { ClaveEquipo(it.categoria, it.nombre, if (it.participanteId == null) it.id else null) }
        .map { (clave, integrantes) -> GrupoChecklist(clave.categoria, clave.nombre, integrantes) }
