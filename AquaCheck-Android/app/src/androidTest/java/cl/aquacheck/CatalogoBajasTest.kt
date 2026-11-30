package cl.aquacheck

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.aquacheck.data.local.AquaCheckDatabase
import cl.aquacheck.data.remote.BuzoRemoto
import cl.aquacheck.data.repository.BuzoRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CatalogoBajasTest {
    @Test fun descargaRetiraSoloFichasAusentes() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,
            AquaCheckDatabase::class.java).build()
        try {
            val repo = BuzoRepository(db)
            val a = BuzoRemoto(1, "Buzo A", "Empresa", "INTERMEDIO", 30, true, false, 90, "", 24.0)
            val b = a.copy(id = 2, nombre = "Buzo B")
            repo.actualizarCatalogo(listOf(a, b))
            val id = repo.todos().first().first { it.nombre == a.nombre }.id
            repo.actualizarCatalogo(listOf(a.copy(edad = 31)))
            val fichas = repo.todos().first()
            assertEquals(1, fichas.size)
            assertEquals(id, fichas.single().id)
            assertEquals(31, fichas.single().edad)
            repo.actualizarCatalogo(emptyList())
            assertEquals(0, repo.todos().first().size)
        } finally { db.close() }
    }
}
