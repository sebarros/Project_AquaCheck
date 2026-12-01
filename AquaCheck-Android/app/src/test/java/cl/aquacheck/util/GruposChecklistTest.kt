package cl.aquacheck.util

import cl.aquacheck.model.EstadoItem
import cl.aquacheck.model.ItemChequeo
import cl.aquacheck.model.SlotEvidencia
import org.junit.Test

class GruposChecklistTest {
    private fun registros(version: Int, buzos: Int): List<ItemChequeo> {
        var id = 0L
        return ChecklistBase.para("Reparación de red pecera", equipoV5 = version == 5, equipoV6 = version == 6)
            .flatMap { plantilla ->
                val participantes = if (plantilla.porBuzo) (1L..buzos.toLong()).toList() else listOf<Long?>(null)
                participantes.map { pid -> ItemChequeo(id = ++id, preChequeoId = 1, participanteId = pid,
                    categoria = plantilla.categoria, nombre = plantilla.nombre, critico = plantilla.critico) }
            }
    }

    @Test fun v6Muestra21PuntosSinEliminarVerificaciones() {
        val items = registros(6, 3)
        val grupos = agruparChecklist(items)
        check(items.size == 36)
        check(grupos.size + SlotEvidencia.entries.size == 21)
        check(grupos.flatMap { it.items }.sortedBy { it.id } == items.sortedBy { it.id })
        check(grupos.filter { it.personal }.all { it.items.size == 3 })
    }

    @Test fun aceptaUnBuzoAdicionalYRegistrosHistoricos() {
        val cuatro = registros(6, 4)
        check(cuatro.size == 45)
        check(agruparChecklist(cuatro).size == 18)
        val historicos = registros(5, 3)
        check(historicos.size == 52)
        check(agruparChecklist(historicos).flatMap { it.items }.sortedBy { it.id } == historicos.sortedBy { it.id })
    }

    @Test fun lasFotosYEstadosSiguenSiendoIndependientes() {
        val items = registros(6, 3).filter { it.nombre == "Regulador" }.mapIndexed { i, item ->
            item.copy(estado = EstadoItem.CUMPLE, fotoUri = if (i == 0) "foto-buzo-1.jpg" else "")
        }
        val grupo = agruparChecklist(items).single()
        check(grupo.items[0].fotoUri == "foto-buzo-1.jpg")
        check(Reglas.erroresChecklist(grupo.items).map { it.itemId } == items.drop(1).map { it.id })
        check(!grupo.items.all { Reglas.erroresItem(it).isEmpty() })
        val unoNoCumple = grupo.items[1].copy(estado = EstadoItem.NO_CUMPLE)
        check(Reglas.erroresItem(unoNoCumple).map { it.campo }.toSet() == setOf(Reglas.CampoItem.FOTO, Reglas.CampoItem.OBSERVACION))
    }

    @Test fun noMezclaEquiposDistintosNiGeneralesConPersonales() {
        val a = registros(6, 3).first()
        val items = listOf(a, a.copy(id = 101, participanteId = 2), a.copy(id = 102, nombre = "Otro equipo"),
            a.copy(id = 103, categoria = "Otra categoría"), a.copy(id = 104, participanteId = null),
            a.copy(id = 105, participanteId = null))
        val grupos = agruparChecklist(items)
        check(grupos.size == 5)
        check(grupos.first().items.map { it.id } == listOf(a.id, 101L))
        check(grupos.flatMap { it.items }.map { it.id }.toSet() == items.map { it.id }.toSet())
    }
}
