package cl.aquacheck.api;
import java.util.*;
public final class Checklist {
 public record Plantilla(String nombre,boolean critico,boolean porBuzo) {}
 public static final List<Plantilla> ITEMS=List.of(
  new Plantilla("Máscara facial con comunicaciones",false,true),
  new Plantilla("Regulador",true,true),
  new Plantilla("Botella de emergencia",true,true),
  new Plantilla("Arnés de escape rápido",false,true),
  new Plantilla("Cinturón de lastro con hebilla de escape",false,true),
  new Plantilla("Umbilical (aire + comunicaciones)",true,true),
  new Plantilla("Profundímetro y reloj de buceo",false,true),
  new Plantilla("Traje térmico, aletas y cuchillo",false,true),
  new Plantilla("Dispositivo de seguimiento de la inmersión",false,true),
  new Plantilla("Maleta de suministro de aire (evidencia)",true,false),
  new Plantilla("Filtros del compresor (evidencia)",true,false),
  new Plantilla("Aletas (evidencia)",true,false),
  new Plantilla("Dispositivo Census (evidencia)",true,false),
  new Plantilla("Compresor operativo",true,false),
  new Plantilla("Filtros Kaeser en buen estado",true,false),
  new Plantilla("Toma de aire alejada del motor del compresor",true,false),
  new Plantilla("Filtros de toma de aire del compresor",false,false),
  new Plantilla("Consola / manifold",false,false),
  new Plantilla("Buzo de emergencia disponible y equipado",true,false),
  new Plantilla("Oxígeno de contingencia disponible",true,false),
  new Plantilla("Señalización visible para embarcaciones",false,false),
  new Plantilla("Comunicaciones probadas",false,false),
  new Plantilla("Condiciones del mar y clima aptas",false,false)
 );
 public static final List<Plantilla> COMPACTO=List.of(
  new Plantilla("Máscara facial, comunicaciones, arnés y lastre",false,true),
  new Plantilla("Regulador",true,true),
  new Plantilla("Botella de emergencia",true,true),
  new Plantilla("Umbilical (aire + comunicaciones)",true,true),
  new Plantilla("Profundímetro, reloj, traje térmico, aletas, cuchillo y seguimiento",false,true),
  new Plantilla("Aletas (evidencia)",true,false),
  new Plantilla("Dispositivo Census (evidencia)",true,false),
  new Plantilla("Maleta de suministro de aire (evidencia)",true,false),
  new Plantilla("Filtros del compresor (evidencia)",true,false),
  new Plantilla("Compresor operativo",true,false),
  new Plantilla("Filtros Kaeser en buen estado",true,false),
  new Plantilla("Toma de aire alejada del motor del compresor",true,false),
  new Plantilla("Filtros de toma de aire, consola y manifold aplicables",false,false),
  new Plantilla("Buzo de emergencia disponible y equipado",true,false),
  new Plantilla("Oxígeno de contingencia disponible",true,false),
  new Plantilla("Señalización, comunicaciones y condiciones del mar verificadas",false,false)
 );
 public static final Map<String,String> TAREAS=Map.of(
  "Reparación de red pecera","Verificación específica de reparación de red pecera",
  "Cambio de red lobera","Verificación específica de cambio de red lobera",
  "Extracción de mortalidad","Verificación específica de extracción de mortalidad",
  "Inspección y mantención de estructuras","Verificación específica de inspección y mantención",
  "Otra faena crítica de buceo","Verificación específica de la tarea declarada"
 );
 public static List<Plantilla> para(Model.DatosFaena f){if(f.plan()==null)return ITEMS;var r=new ArrayList<>(COMPACTO);r.add(new Plantilla(TAREAS.getOrDefault(Objects.toString(f.tipoFaena(),""),"Verificación específica de la tarea declarada"),false,false));return List.copyOf(r);}
 public static List<Plantilla> todas(){var r=new ArrayList<>(ITEMS);r.addAll(COMPACTO);TAREAS.values().forEach(t->r.add(new Plantilla(t,false,false)));return r;}
 private Checklist() {}
}
