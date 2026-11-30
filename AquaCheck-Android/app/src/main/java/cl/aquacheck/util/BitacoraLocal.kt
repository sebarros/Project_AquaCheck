package cl.aquacheck.util
import cl.aquacheck.model.Participante
import cl.aquacheck.data.remote.BitacoraRemota
import com.google.gson.Gson

object BitacoraLocal {
    fun leer(p: Participante, observacion: String = ""): List<BitacoraRemota> = if (p.postRegistrosJson.isNotBlank()) {
        Gson().fromJson(p.postRegistrosJson, Array<BitacoraRemota>::class.java).toList()
    } else if (p.postRegistrado) listOf(BitacoraRemota(p.buzoId, p.postProfundidad, p.postTiempo, p.postVelDescenso,
        p.postVelAscenso, p.postCondicion, observacion, postSaturacion = p.postSaturacion)) else emptyList()
    fun guardar(registros: List<BitacoraRemota>): String = Gson().toJson(registros)
}
