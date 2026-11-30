package cl.aquacheck.data.remote

fun ItemRemoto.corregible(): Boolean = estado in setOf("OBSERVADO", "NO_CUMPLE") && cl.aquacheck.util.ChecklistBase.todas.any { it.nombre == nombre && !it.critico }

class RevisionRepository(private val api: AquaApi) {
    suspend fun cargar() = BandejaRemota(api.faenas(), api.alertas(), api.centros())
    suspend fun detalle(id: String): DetalleRemoto {
        val r = api.faena(id)
        if (!r.isSuccessful) throw retrofit2.HttpException(r)
        return DetalleRemoto(requireNotNull(r.body()), api.revision(id), api.evidencias(id))
    }
    suspend fun solicitar(f: FaenaRemota, comentario: String) = api.solicitar(f.id, SolicitudRevisionRemota(f.version,
            comentario.trim()))
    suspend fun corregir(f: FaenaRemota, seleccion: Set<Int>, comentario: String): FaenaRemota {
        require(seleccion.isNotEmpty() && comentario.trim().length in 5..1000)
        require(seleccion.all {
            it in f.datos.items.indices && f.datos.items[it].corregible()
            })
        val items = f.datos.items.mapIndexed {
            i, item -> if (i in seleccion) item.copy(estado = "CUMPLE", observacion = comentario.trim()) else item
        }
        return api.corregir(f.id, CorreccionRemota(f.version, items, comentario.trim()))
    }
    suspend fun decidir(f: FaenaRemota, accion: String, comentario: String) = api.decidir(f.id, DecisionRemota(f.version,
            accion, comentario.trim()))
    suspend fun revisar(id: String) = api.revisar(id)
}
data class BandejaRemota(val faenas: List<FaenaRemota> = emptyList(), val alertas: List<AlertaRemota> = emptyList(),
    val centros: List<CentroRemoto> = emptyList(), val buzos: List<BuzoRemoto> = emptyList())
data class DetalleRemoto(val faena: FaenaRemota, val revision: RevisionRemota, val fotos: List<EvidenciaRemota>)
