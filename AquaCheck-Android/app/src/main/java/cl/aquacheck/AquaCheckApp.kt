package cl.aquacheck

 

import android.app.Application
import cl.aquacheck.data.local.AquaCheckDatabase
import cl.aquacheck.data.repository.BuzoRepository
import cl.aquacheck.data.repository.PreChequeoRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

 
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
         
    }
}
