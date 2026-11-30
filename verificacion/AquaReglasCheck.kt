import cl.aquacheck.model.*
import cl.aquacheck.util.Reglas
fun main() {
    val b = Buzo(nombre = "Buzo ficticio", categoria = CategoriaBuzo.INTERMEDIO, empresa = "Empresa",
        edad = 45, notaEscuela = 90, imc = 24.0)
    val i = ItemChequeo(preChequeoId = 1, categoria = "Equipo", nombre = "Compresor operativo", critico = true,
        estado = EstadoItem.CUMPLE, fotoUri = "file:///foto.jpg")
    val p = Participante(preChequeoId = 1, buzoId = 1, nombre = "Buzo", categoria = CategoriaBuzo.INTERMEDIO,
        funcion = FuncionBuzo.OPERATIVO, postVelDescenso = 24, postVelAscenso = 9, postProfundidad = 20)
    fun caso(nombre:String, ok:Boolean) {
        check(ok) { nombre };
        println("OK: $nombre")
    }
    caso("Edad 45 habilitada", Reglas.estaHabilitado(b))
    caso("Edad 46 sin test bloqueada", !Reglas.estaHabilitado(b.copy(edad = 46)))
    caso("IMC alterado bloqueado", !Reglas.estaHabilitado(b.copy(imc = 40.0)))
    caso("Verde preliminar", Reglas.calcularResultado(listOf(i), NivelSalud.OK) == Resultado.CUMPLE)
    caso("Amarillo preliminar", Reglas.calcularResultado(listOf(i.copy(estado = EstadoItem.OBSERVADO)),
            NivelSalud.OK) == Resultado.OBSERVADO)
    caso("Rojo por no cumple crítico", Reglas.calcularResultado(listOf(i.copy(estado = EstadoItem.NO_CUMPLE)),
            NivelSalud.OK) == Resultado.REQUIERE_REVISION)
    caso("Foto crítica faltante", Reglas.erroresItem(i.copy(fotoUri = "")).any { it.campo == Reglas.CampoItem.FOTO })
    caso("Límites de velocidad sin alerta", Reglas.alarmasInmersion(p, 20).isEmpty())
    caso("Exceso velocidad genera alertas", Reglas.alarmasInmersion(p.copy(postVelDescenso = 25, postVelAscenso = 10),
            20).size >= 2)
}
