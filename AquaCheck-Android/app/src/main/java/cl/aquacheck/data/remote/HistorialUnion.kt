package cl.aquacheck.data.remote

import cl.aquacheck.model.PreChequeo

// El servidor prevalece sobre una copia ya sincronizada si su cierre o bitácora cambiaron.
fun usarVersionRemota(local: PreChequeo, remota: FaenaRemota): Boolean =
    local.remotoId.isNotBlank() && local.remotoId == remota.id && local.syncEstado == "SINCRONIZADO" &&
        (local.cerrado != remota.cerrado || local.resultado?.name != remota.evaluacion?.resultado ||
            (!local.postCompletado && remota.bitacoras.isNotEmpty()))

fun faenasLocalesVisibles(locales: List<PreChequeo>, remotas: List<FaenaRemota>): List<PreChequeo> {
    val porId = remotas.associateBy { it.id }
    return locales.filterNot { local -> porId[local.remotoId]?.let { usarVersionRemota(local, it) } == true }
}

fun faenasSoloRemotas(locales: List<PreChequeo>, remotas: List<FaenaRemota>): List<FaenaRemota> {
    val idsLocales = faenasLocalesVisibles(locales, remotas).map { it.remotoId }.filter { it.isNotBlank() }.toSet()
    return remotas.distinctBy { it.id }.filterNot { it.id in idsLocales }
}
