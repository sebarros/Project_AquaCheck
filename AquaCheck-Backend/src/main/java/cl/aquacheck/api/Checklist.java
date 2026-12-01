package cl.aquacheck.api;
import java.util.*;
public final class Checklist {
    public record Plantilla(String nombre, boolean critico, boolean porBuzo) {}
    public static final List<Plantilla> ITEMS = List.of(
        new Plantilla("Máscara facial con comunicaciones", false, true),
        new Plantilla("Regulador", true, true),
        new Plantilla("Botella de emergencia", true, true),
        new Plantilla("Arnés de escape rápido", false, true),
        new Plantilla("Cinturón de lastro con hebilla de escape", false, true),
        new Plantilla("Umbilical (aire + comunicaciones)", true, true),
        new Plantilla("Profundímetro y reloj de buceo", false, true),
        new Plantilla("Traje térmico, aletas y cuchillo", false, true),
        new Plantilla("Dispositivo de seguimiento de la inmersión", false, true),
        new Plantilla("Maleta de suministro de aire", true, false),
        new Plantilla("Filtros del compresor", true, false),
        new Plantilla("Aletas", true, false),
        new Plantilla("Dispositivo Census", true, false),
        new Plantilla("Compresor operativo", true, false),
        new Plantilla("Filtros Kaeser en buen estado", true, false),
        new Plantilla("Toma de aire alejada del motor del compresor", true, false),
        new Plantilla("Filtros de toma de aire del compresor", false, false),
        new Plantilla("Consola / manifold", false, false),
        new Plantilla("Buzo de emergencia disponible y equipado", true, false),
        new Plantilla("Oxígeno de contingencia disponible", true, false),
        new Plantilla("Señalización visible para embarcaciones", false, false),
        new Plantilla("Comunicaciones probadas", false, false),
        new Plantilla("Condiciones del mar y clima aptas", false, false)
    );
    public static final List<Plantilla> COMPACTO = List.of(
        new Plantilla("Máscara facial, comunicaciones, arnés y lastre", false, true),
        new Plantilla("Regulador", true, true),
        new Plantilla("Botella de emergencia", true, true),
        new Plantilla("Umbilical (aire + comunicaciones)", true, true),
        new Plantilla("Profundímetro, reloj, traje térmico, aletas, cuchillo y seguimiento", false, true),
        new Plantilla("Aletas", true, false),
        new Plantilla("Dispositivo Census", true, false),
        new Plantilla("Maleta de suministro de aire", true, false),
        new Plantilla("Filtros del compresor", true, false),
        new Plantilla("Compresor operativo", true, false),
        new Plantilla("Filtros Kaeser en buen estado", true, false),
        new Plantilla("Toma de aire alejada del motor del compresor", true, false),
        new Plantilla("Filtros de toma de aire, consola y manifold aplicables", false, false),
        new Plantilla("Buzo de emergencia disponible y equipado", true, false),
        new Plantilla("Oxígeno de contingencia disponible", true, false),
        new Plantilla("Señalización, comunicaciones y condiciones del mar verificadas", false, false)
    );
    public static final List<Plantilla> RESUMIDO = List.of(
        new Plantilla("Regulador, botella de emergencia y umbilical", true, true),
        new Plantilla("Máscara y comunicaciones, arnés, lastre, traje, cuchillo, profundímetro, reloj, aletas y seguimiento",
            false, true),
        new Plantilla("Aletas", true, false),
        new Plantilla("Dispositivo Census", true, false),
        new Plantilla("Maleta de suministro de aire", true, false),
        new Plantilla("Filtros del compresor", true, false),
        new Plantilla("Compresor operativo, filtros Kaeser y ubicación de toma de aire", true, false),
        new Plantilla("Filtros de toma de aire, consola y manifold aplicables", false, false),
        new Plantilla("Buzo de emergencia disponible y equipado", true, false),
        new Plantilla("Oxígeno de contingencia disponible", true, false),
        new Plantilla("Señalización, comunicaciones y condiciones del mar verificadas", false, false)
    );
    public static final List<Plantilla> POR_ROL = List.of(
        new Plantilla("Regulador, botella de emergencia, umbilical y manifold block", true, true),
        new Plantilla("Máscara facial con comunicaciones, arnés y lastre de escape rápido, traje, cuchillo, profundímetro, reloj, aletas y dispositivo de buceo", false, true),
        new Plantilla("Aletas", true, false),
        new Plantilla("Dispositivo Census", true, false),
        new Plantilla("Maleta de suministro de aire", true, false),
        new Plantilla("Filtros del compresor", true, false),
        new Plantilla("Compresor operativo, filtros Kaeser y ubicación de toma de aire", true, false),
        new Plantilla("Filtros tomadores de aire y consola", false, false),
        new Plantilla("Buzo de emergencia disponible y equipado", true, false),
        new Plantilla("Oxígeno de contingencia disponible", true, false),
        new Plantilla("Señalización, comunicaciones y condiciones del mar verificadas", false, false)
    );
    public static final List<Plantilla> INDIVIDUAL = List.of(
        new Plantilla("Regulador", true, true),
        new Plantilla("Botella de emergencia", true, true),
        new Plantilla("Umbilical", true, true),
        new Plantilla("Manifold block", true, true),
        new Plantilla("Máscara facial con comunicaciones", false, true),
        new Plantilla("Arnés de escape rápido", false, true),
        new Plantilla("Cinturón de lastre con hebilla de escape", false, true),
        new Plantilla("Traje térmico", false, true),
        new Plantilla("Cuchillo", false, true),
        new Plantilla("Profundímetro", false, true),
        new Plantilla("Reloj de buceo", false, true),
        new Plantilla("Aletas", true, true),
        new Plantilla("Dispositivo Census", true, true),
        new Plantilla("Maleta de suministro de aire", true, false),
        new Plantilla("Filtros del compresor", true, false),
        new Plantilla("Compresor operativo", true, false),
        new Plantilla("Filtros Kaeser en buen estado", true, false),
        new Plantilla("Toma de aire alejada del motor del compresor", true, false),
        new Plantilla("Filtros de toma de aire del compresor", false, false),
        new Plantilla("Consola de superficie", false, false),
        new Plantilla("Buzo de emergencia disponible", true, false),
        new Plantilla("Oxígeno de contingencia disponible", true, false),
        new Plantilla("Señalización visible para embarcaciones", false, false),
        new Plantilla("Comunicaciones probadas", false, false),
        new Plantilla("Condiciones del mar y clima aptas", false, false)
    );
    public static final List<Plantilla> COMPACTO_V6 = List.of(
        new Plantilla("Regulador", true, true),
        new Plantilla("Botella de emergencia", true, true),
        new Plantilla("Umbilical", true, true),
        new Plantilla("Manifold block", true, true),
        new Plantilla("Aletas", true, true),
        new Plantilla("Dispositivo Census", true, true),
        new Plantilla("Máscara y comunicaciones", false, true),
        new Plantilla("Arnés y lastre de escape", false, true),
        new Plantilla("Instrumentación y seguimiento", false, true),
        new Plantilla("Maleta de suministro de aire", true, false),
        new Plantilla("Filtros del compresor", true, false),
        new Plantilla("Compresor operativo", true, false),
        new Plantilla("Toma de aire y filtros Kaeser", true, false),
        new Plantilla("Buzo de emergencia disponible", true, false),
        new Plantilla("Oxígeno de contingencia disponible", true, false),
        new Plantilla("Señalización y comunicaciones probadas", false, false),
        new Plantilla("Condiciones del mar aptas", false, false)
    );
    public static final Map<String, String> TAREAS = Map.of(
        "Reparación de red pecera", "Verificación específica de reparación de red pecera",
        "Cambio de red lobera", "Verificación específica de cambio de red lobera",
        "Extracción de mortalidad", "Verificación específica de extracción de mortalidad",
        "Inspección y mantención de estructuras", "Verificación específica de inspección y mantención",
        "Otra faena crítica de buceo", "Verificación específica de la tarea declarada"
    );
    public static final Map<String, String> TAREAS_RESUMIDAS = Map.of(
        "Reparación de red pecera", "Zona de reparación, recursos y riesgos de la red revisados",
        "Cambio de red lobera", "Área de cambio, recursos y riesgos de la red revisados",
        "Extracción de mortalidad", "Sector de extracción, recursos y riesgos de la tarea revisados",
        "Inspección y mantención de estructuras", "Puntos de inspección, recursos y riesgos de la estructura revisados",
        "Otra faena crítica de buceo", "Alcance, recursos y riesgos específicos de la tarea revisados"
    );
    public static List<Plantilla> para(Model.DatosFaena f) {
        if (f.plan() == null)return ITEMS;
        boolean v3 = List.of("EQUIPO_CONFIRMADO_V3").equals(f.plan().confirmaciones());
        boolean v4 = List.of("EQUIPO_CONFIRMADO_V4").equals(f.plan().confirmaciones());
        boolean v5 = List.of("EQUIPO_CONFIRMADO_V5").equals(f.plan().confirmaciones());
        boolean v6 = List.of("EQUIPO_CONFIRMADO_V6").equals(f.plan().confirmaciones());
        var r = new ArrayList<>(v6 ? COMPACTO_V6 : v5 ? INDIVIDUAL : v4 ? POR_ROL : v3 ? RESUMIDO : COMPACTO);
        var tareas = v3 || v4 || v5 || v6 ? TAREAS_RESUMIDAS : TAREAS;
        r.add(new Plantilla(tareas.getOrDefault(Objects.toString(f.tipoFaena(), ""), v3 || v4 || v5 || v6 ? TAREAS_RESUMIDAS.get("Otra faena crítica de buceo") : "Verificación específica de la tarea declarada"),
                false, false));
        return List.copyOf(r);
    }
    public static List<Plantilla> todas() {
        var r = new ArrayList<>(ITEMS);
        r.addAll(COMPACTO);
        r.addAll(RESUMIDO);
        r.addAll(POR_ROL);
        r.addAll(INDIVIDUAL);
        r.addAll(COMPACTO_V6);
        TAREAS.values().forEach(t -> r.add(new Plantilla(t, false, false)));
        TAREAS_RESUMIDAS.values().forEach(t -> r.add(new Plantilla(t, false, false)));
        return r;
    }
    private Checklist() {}
}
