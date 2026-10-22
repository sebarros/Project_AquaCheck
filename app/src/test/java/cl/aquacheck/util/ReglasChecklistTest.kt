package cl.aquacheck.util

import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.ItemChequeo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasChecklistTest {

    private fun item(estado: EstadoItem, obs: String = "", foto: String = "file:///f.jpg") =
        ItemChequeo(id = 1, preChequeoId = 1, categoria = "C", nombre = "Regulador", critico = true,
            estado = estado, observacion = obs, fotoUri = foto)

    @Test
    fun cumpleSinFoto_pideFoto() {
        val errores = Reglas.erroresItem(item(EstadoItem.CUMPLE, foto = ""))
        assertEquals(listOf(Reglas.CampoItem.FOTO), errores.map { it.campo })
    }

    @Test
    fun cumpleConFoto_noTieneErrores() {
        assertTrue(Reglas.erroresItem(item(EstadoItem.CUMPLE)).isEmpty())
    }

    @Test
    fun observadoSinTexto_pideObservacion() {
        val errores = Reglas.erroresItem(item(EstadoItem.OBSERVADO, obs = "ab"))
        assertEquals(listOf(Reglas.CampoItem.OBSERVACION), errores.map { it.campo })
    }

    @Test
    fun pendiente_pideOpcionYFoto() {
        val errores = Reglas.erroresItem(item(EstadoItem.PENDIENTE, foto = ""))
        assertEquals(listOf(Reglas.CampoItem.ESTADO, Reglas.CampoItem.FOTO), errores.map { it.campo })
    }

    @Test
    fun noCumpleConTodo_esValido() {
        assertTrue(Reglas.erroresChecklist(listOf(item(EstadoItem.NO_CUMPLE, obs = "Válvula con fuga"))).isEmpty())
    }
}
