import cl.aquacheck.util.PlantillasAst
fun main() {
 val tipos=listOf("Reparación de red pecera", "Cambio de red lobera", "Extracción de mortalidad", "Inspección y mantención de estructuras", "Otra faena crítica de buceo")
 var n=0
 for(t in tipos) for(i in PlantillasAst.descripciones(t).indices) {
  val riesgos=PlantillasAst.riesgos(t,i)
  val controles=riesgos.map { PlantillasAst.controlesPropuestos(t,i,it) }
  check(controles.distinct().size==riesgos.size)
  for(c in controles){check(c.isNotEmpty() && c.joinToString("; ").length<=500);n++}
  check(PlantillasAst.controlesPropuestos(t,i,"Otro riesgo").isEmpty())
 }
 println("AST: $n opciones de riesgo con controles diferenciados; 25 casos de riesgo no catalogado sin controles automáticos.")
}
