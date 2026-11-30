import cl.aquacheck.util.*
fun main() {
    var n=0
    fun test(ok: Boolean, msg: String) { check(ok) {msg}; n++; println("OK: $msg") }
    test(PlanInmersion.limite(20,"AMERICANA")==48,"Redondeo americano")
    test(PlanInmersion.limite(20,"ESPANOLA")==50,"Redondeo español")
    test(PlanInmersion.limite(12,"AMERICANA")==163,"Fila 12 m")
    test(PlanInmersion.limite(16,"AMERICANA")==74,"Fila 16,5 m")
    test(PlanInmersion.limite(6,"AMERICANA")==null,"Sin extrapolación")
    test(PlanInmersion.limite(41,"ESPANOLA")==null,"Fuera de alcance")
    test(PlanInmersion.desviaciones(20,60,"AMERICANA",20,25,24,9,false).any { "tabulado" in it },"Desviación registrada")
    test(PlanInmersion.desviaciones(20,20,"AMERICANA",20,25,24,9,true).any { "residual" in it },"Inmersión adicional requiere revisión")
    val t=ChecklistBase.para("Reparación de red pecera",equipoV5=true)
    test(t.sumOf { if(it.porBuzo) 3L else 1L }==52L,"Plantilla individual de 52 controles")
    test(t.filter { it.porBuzo }.any { it.nombre=="Aletas" && it.critico },"Aletas individuales")
    test(ChecklistBase.para("Reparación de red pecera",equipoV4=true).sumOf { if(it.porBuzo) 3L else 1L }==16L,"Histórico V4 intacto")
    println("Total Kotlin V5: $n")
}
