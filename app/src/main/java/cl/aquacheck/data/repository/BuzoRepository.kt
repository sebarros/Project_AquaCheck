package cl.aquacheck.data.repository

// ARCHIVO: Repositorio de buzos: fichas y carga inicial del catálogo.

import cl.aquacheck.data.local.AquaCheckDatabase
import cl.aquacheck.model.Buzo
import cl.aquacheck.util.Catalogos

class BuzoRepository(db: AquaCheckDatabase) {

    private val dao = db.buzoDao()

    fun todos() = dao.observarTodos()

    /** Carga las fichas iniciales solo la primera vez (si la tabla está vacía). */
    suspend fun cargarCatalogoInicial() {
        if (dao.contar() == 0) dao.insertar(Catalogos.buzosIniciales)
    }

    /** Crea la ficha si no tiene id; si ya existe, la actualiza. */
    suspend fun guardar(buzo: Buzo) {
        if (buzo.id == 0L) dao.insertar(buzo) else dao.actualizar(buzo)
    }
}
