package cl.aquacheck.api;
import java.time.Instant;
import java.util.*;
import static cl.aquacheck.api.Model.*;
public class CasosReglas {
    static final Reglas R = new Reglas(18.5, 30);
    static final UUID FAENA = UUID.randomUUID();
    static final Buzo B1 = new Buzo(1L, "Buzo uno", Categoria.INTERMEDIO, "Empresa", 34, true, false,
        90, "", 24.0);
    static final Buzo B2 = new Buzo(2L, "Buzo dos", Categoria.INTERMEDIO, "Empresa", 45, true, false,
        90, "", 24.0);
    static final Map<Long, Buzo> BUZOS = Map.of(1L, B1, 2L, B2);
    static Participante persona(long id, Funcion f, boolean descanso, int saturacion) {
        return new Participante(id, f, true, 36.5, 120, 80, saturacion, 70, null, false, descanso, false,
            false);
    }
    static final List<Participante> PS = List.of(persona(1, Funcion.OPERATIVO, false, 98), persona(2,
            Funcion.EMERGENCIA, false, 98));
    static final List<Evidencia> FOTOS = new ArrayList<>();
    static final List<Item> ITEMS = new ArrayList<>();
    static {
        for (var t:Checklist.ITEMS) {
            for (Long id:t.porBuzo()?List.of(1L, 2L):Collections.<Long>singletonList(null)) {
                UUID foto = UUID.randomUUID();
                FOTOS.add(new Evidencia(foto, FAENA, null, t.nombre(), id, Instant.now(), "supervisor",
                        "REGISTRADA", "image/jpeg", null, ""));
                ITEMS.add(new Item(id, t.nombre(), Estado.CUMPLE, "", foto));
            }
        }
        for (var n:List.of("Equipo de buceo", "Buzos equipados", "Check pre-buceo firmado"))FOTOS.add(new Evidencia(UUID.randomUUID(),
                FAENA, null, n, null, Instant.now(), "supervisor", "REGISTRADA", "image/jpeg", null, ""));
        for (var e:Equipo.values())FOTOS.add(new Evidencia(UUID.randomUUID(), FAENA, e, null, null, Instant.now(),
                "supervisor", "REGISTRADA", "image/jpeg", null, ""));
    }
    static DatosFaena datos(List<Participante> ps, List<Item> items) {
        return new DatosFaena(1L, "Empresa", "Supervisor ficticio", 20, "Inspección", true, true, List.of(new Paso("Preparar equipos",
                "Revisar equipos"), new Paso("Probar suministro", "Controlar suministro"), new Paso("Ejecutar tarea",
                "Controlar tarea")), ps, items);
    }
    static void comprobar(boolean ok, String caso) {
        if (!ok)throw new AssertionError(caso);
        System.out.println("OK: " + caso);
    }
    public static void main(String[] args) {
        var base = datos(PS, ITEMS);
        comprobar(R.evaluar(base, BUZOS, FOTOS).resultado() == Resultado.CUMPLE, "Verde, edad 45 no exige test");
        var mayor = new Buzo(2L, "Buzo dos", Categoria.INTERMEDIO, "Empresa", 46, true, false, 90, "",
            24.0);
        comprobar(!R.evaluar(base, Map.of(1L, B1, 2L, mayor), FOTOS).aprobado(), "Mayor de 45 sin test bloqueado");
        var vigente = new Buzo(2L, "Buzo dos", Categoria.INTERMEDIO, "Empresa", 46, true, true, 90, "",
            24.0);
        comprobar(R.evaluar(base, Map.of(1L, B1, 2L, vigente), FOTOS).aprobado(), "Mayor con test vigente");
        var amarillo = R.evaluar(datos(List.of(persona(1, Funcion.OPERATIVO, true, 98), PS.get(1)), ITEMS),
            BUZOS, FOTOS);
        comprobar(amarillo.resultado() == Resultado.OBSERVADO && !amarillo.aprobado(), "Amarillo no autoriza");
        comprobar(R.evaluar(datos(List.of(persona(1, Funcion.OPERATIVO, false, 94), PS.get(1)), ITEMS),
                BUZOS, FOTOS).resultado() == Resultado.REQUIERE_REVISION, "Parámetro académico alterado bloqueado");
        comprobar(R.evaluar(base, BUZOS, FOTOS.stream().filter(e -> e.equipo() != Equipo.MALETA).toList()).resultado() == Resultado.REQUIERE_REVISION,
            "Foto obligatoria faltante");
        for (String nombre:List.of("Compresor operativo", "Buzo de emergencia disponible y equipado")) {
            var fallas = ITEMS.stream().map(i -> i.nombre().equals(nombre)?new Item(i.participanteId(),
                    i.nombre(), Estado.NO_CUMPLE, "Falla simulada", i.evidenciaId()):i).toList();
            comprobar(R.evaluar(datos(PS, fallas), BUZOS, FOTOS).resultado() == Resultado.REQUIERE_REVISION,
                "Bloqueo: " + nombre);
        }
        comprobar(!R.evaluar(datos(PS, List.of()), BUZOS, FOTOS).aprobado(), "Checklist omitido no autoriza");
        var imc = new Buzo(1L, "Buzo uno", Categoria.INTERMEDIO, "Empresa", 34, true, false, 90, "", null);
        comprobar(!R.evaluar(base, Map.of(1L, imc, 2L, B2), FOTOS).aprobado(), "IMC faltante bloquea");
        comprobar(R.alarmas(new Bitacora(1L, 20, 30, 24, 9, "Sin novedad", "", "SIMULACION"), 20, Categoria.INTERMEDIO).isEmpty(),
            "Límites 24/9 sin alerta");
        comprobar(R.alarmas(new Bitacora(1L, 20, 30, 25, 10, "Sin novedad", "", "SIMULACION"), 20, Categoria.INTERMEDIO).size() == 2,
            "Exceso 24/9 genera dos alertas");
    }
}
