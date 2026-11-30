package cl.aquacheck

// ARCHIVO: Clase Application: crea una sola vez los repositorios que usan los ViewModels y carga el catálogo inicial.

import android.app.Application
import cl.aquacheck.data.local.AquaCheckDatabase
import cl.aquacheck.data.repository.BuzoRepository
import cl.aquacheck.data.repository.PreChequeoRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Crea los repositorios una sola vez; los ViewModels los obtienen desde aquí (sin librerías de DI). */
class AquaCheckApp : Application() {
    private val baseDeDatos by lazy { AquaCheckDatabase.obtener(this) }
    val sesionRepository by lazy { cl.aquacheck.data.remote.SessionRepository(this) }
    val syncRepository by lazy {
        cl.aquacheck.data.remote.SyncRepository(baseDeDatos, this)
    }
    val historialCompartido by lazy {
        cl.aquacheck.data.remote.HistorialCompartidoRepository(baseDeDatos.historialCacheDao())
    }
    val repositorio by lazy { PreChequeoRepository(baseDeDatos) }
    val buzoRepositorio by lazy { BuzoRepository(baseDeDatos) }

    override fun onCreate() {
        super.onCreate()
        // Catálogo obtenido del servidor al iniciar sesión; Room mantiene su última copia.
    }
}
