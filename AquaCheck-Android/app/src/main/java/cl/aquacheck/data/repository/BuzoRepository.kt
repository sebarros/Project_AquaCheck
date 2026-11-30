package cl.aquacheck.data.repository

// ARCHIVO: Repositorio de buzos: fichas y carga inicial del catálogo.

import cl.aquacheck.data.local.AquaCheckDatabase
import cl.aquacheck.model.Buzo
import cl.aquacheck.util.Catalogos
import cl.aquacheck.data.remote.AquaApi
import cl.aquacheck.data.remote.BuzoRemoto
import cl.aquacheck.model.CategoriaBuzo
import androidx.room.withTransaction
import kotlinx.coroutines.flow.first

class BuzoRepository(private val db: AquaCheckDatabase) {

    private val dao = db.buzoDao()

    fun todos() = dao.observarTodos()

    /** Carga las fichas iniciales solo la primera vez (si la tabla está vacía). */
    suspend fun cargarCatalogoInicial() {
        if (dao.contar() == 0) dao.insertar(Catalogos.buzosIniciales)
    }

    suspend fun refrescar(api: AquaApi) {
        actualizarCatalogo(api.buzos())
    }

    suspend fun actualizarCatalogo(remotos: List<BuzoRemoto>) {
        db.withTransaction {
            val locales = dao.observarTodos().first()
            val identidades = remotos.map { it.nombre to it.empresa }.toSet()
            for (local in locales) {
                if ((local.nombre to local.empresa) !in identidades) dao.eliminar(local.id)
            }
            for (b in remotos) {
                val previo = locales.singleOrNull { it.nombre == b.nombre && it.empresa == b.empresa }
                val local = Buzo(previo?.id ?: 0, b.nombre, CategoriaBuzo.valueOf(b.categoria), b.empresa,
                    b.edad, b.examenVigente, b.testEsfuerzo, b.notaEscuela, b.restriccion.orEmpty(), b.imc)
                guardar(local)
            }
        }
    }
    suspend fun guardarRemoto(api: AquaApi, buzo: Buzo) {
        val previo = dao.observarTodos().first().firstOrNull { it.id == buzo.id }
        val remoto = if (previo == null) null else api.buzos().singleOrNull {
            it.nombre == previo.nombre && it.empresa == previo.empresa
        } ?: error("Ficha remota no encontrada")
        val dto = BuzoRemoto(remoto?.id ?: 0, buzo.nombre, buzo.empresa, buzo.categoria.name, buzo.edad,
            buzo.examenVigente, buzo.testEsfuerzo, buzo.notaEscuela, buzo.restriccion, buzo.imc)
        if (remoto == null) api.crearBuzo(dto) else api.editarBuzo(remoto.id, dto)
        guardar(buzo)
    }
    /** Crea la ficha si no tiene id; si ya existe, la actualiza. */
    suspend fun guardar(buzo: Buzo) {
        if (buzo.id == 0L) dao.insertar(buzo) else dao.actualizar(buzo)
    }
}
