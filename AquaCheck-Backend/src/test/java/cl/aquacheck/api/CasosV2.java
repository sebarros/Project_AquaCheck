package cl.aquacheck.api;
import java.time.*;
import java.util.*;
import static cl.aquacheck.api.Model.*;
public class CasosV2 {
    static int n;
    static void test(boolean ok, String nombre) {
        if (!ok)throw new AssertionError(nombre);
        n++;
        System.out.println("OK: " + nombre);
    }
    static final Buzo B3 = new Buzo(3L, "Buzo tres", Categoria.INTERMEDIO, "Empresa", 30, true, true,
        90, "", 24.0);
    static final Map<Long, Buzo> B = Map.of(1L, CasosReglas.B1, 2L, CasosReglas.B2, 3L, B3);
    static final List<Participante> PS = List.of(CasosReglas.PS.get(0), CasosReglas.PS.get(1), CasosReglas.persona(3,
            Funcion.OPERATIVO, false, 98));
    static final List<String> N = List.of("Supervisor ficticio", "Asistente ficticio", "Buzo uno", "Buzo dos",
        "Buzo tres");
    static Plan plan(List<String> n, int tiempo, int limite) {
        return new Plan("Asistente ficticio", tiempo, "ESPANOLA", "Referencia académica ficticia", true,
            n, limite);
    }
    static DatosFaena datos(Plan p, List<Participante> ps, List<Item> items, String tipo) {
        var d = CasosReglas.datos(ps, items);
        return new DatosFaena(1L, "Empresa", d.supervisorBuceo(), 20, tipo, true, true, d.pasos().stream().map(s -> new Paso(s.descripcion(),
                s.medidaControl(), "Riesgo simulado")).toList(), ps, items, p);
    }
    public static void main(String[] args) {
        var p = plan(N, 25, 30);
        var d = datos(p, PS, List.of(), "Reparación de red pecera");
        test(AutorizacionPolicy.validarPlan(d, B).isEmpty(), "Equipo mínimo y plan declarado");
        test(!AutorizacionPolicy.validarPlan(datos(p, PS.subList(0, 2), List.of(), d.tipoFaena()), B).isEmpty(),
            "Dotación insuficiente");
        test(!AutorizacionPolicy.validarPlan(datos(p, List.of(PS.get(0), PS.get(1), PS.get(0)), List.of(),
                d.tipoFaena()), B).isEmpty(), "Sin integrantes duplicados");
        test(!AutorizacionPolicy.validarPlan(datos(plan(N.subList(0, 4), 25, 30), PS, List.of(), d.tipoFaena()),
                B).isEmpty(), "Confirmaciones individuales");
        test(!AutorizacionPolicy.validarPlan(datos(plan(N, 35, 30), PS, List.of(), d.tipoFaena()), B).isEmpty(),
            "Tiempo previsto superior al límite declarado");
        test(Checklist.para(d).size()<Checklist.ITEMS.size(), "Plantilla más corta");
        test(!Checklist.para(d).equals(Checklist.para(datos(p, PS, List.of(), "Extracción de mortalidad"))),
            "Checklist por tipo de tarea");
        var fotos = new ArrayList<Evidencia>();
        var items = new ArrayList<Item>();
        var id = UUID.randomUUID();
        var now = Instant.now();
        for (var t:Checklist.para(d))for (Long pid:t.porBuzo()?List.of(1L, 2L, 3L):Collections.<Long>singletonList(null)) {
            var foto = UUID.randomUUID();
            items.add(new Item(pid, t.nombre(), Estado.CUMPLE, "", foto));
            fotos.add(new Evidencia(foto, id, null, t.nombre(), pid, now, "supervisor", "REGISTRADA",
                    "image/jpeg", null, ""));
        }
        for (var e:Equipo.values())fotos.add(new Evidencia(UUID.randomUUID(), id, e, null, null, now,
                "supervisor", "REGISTRADA", "image/jpeg", null, ""));
        for (var nombre:List.of("Equipo de buceo", "Buzos equipados", "Check pre-buceo firmado"))fotos.add(new Evidencia(UUID.randomUUID(),
                id, null, nombre, null, now, "supervisor", "REGISTRADA", "image/jpeg", null, ""));
        d = datos(p, PS, items, d.tipoFaena());
        var e = CasosReglas.R.evaluar(d, B, fotos);
        test(e.aprobado(), "Evaluación completa V2 verde");
        test(!CasosReglas.R.evaluar(d, B, fotos.stream().filter(x -> x.equipo() != Equipo.CENSUS).toList()).aprobado(),
            "Foto crítica obligatoria");
        var f = new Faena(id, 1L, d, "supervisor", now, false, e, null, List.of());
        var puerto = new AutorizacionPolicy.Puerto(1L, "SIN_RESTRICCION", "Verificado", "jefe", now.minusSeconds(10));
        test(RevisionPolicy.estado(f, "ENVIADA").equals("PENDIENTE_REVISION"), "Verde no equivale a autorizada");
        test(AutorizacionPolicy.autorizar(f, "ENVIADA", puerto, now), "Decisión interna con puerto vigente");
        test(!AutorizacionPolicy.autorizar(f, "ENVIADA", null, now), "Puerto desconocido bloquea");
        test(!AutorizacionPolicy.autorizar(f, "ENVIADA", new AutorizacionPolicy.Puerto(1L, "RESTRINGIDO",
                "Restricción", "jefe", now), now), "Puerto restringido bloquea");
        test(!AutorizacionPolicy.autorizar(f, "ENVIADA", new AutorizacionPolicy.Puerto(1L, "SIN_RESTRICCION",
                "Verificado", "jefe", now.minusSeconds(14400)), now), "Verificación vencida bloquea");
        test(!AutorizacionPolicy.autorizar(f, "ENVIADA", new AutorizacionPolicy.Puerto(2L, "SIN_RESTRICCION",
                "Verificado", "jefe", now), now), "Centro distinto bloquea");
        test(!AutorizacionPolicy.autorizar(f, "RECHAZADA", puerto, now), "Rechazo no se omite");
        test(!AutorizacionPolicy.autorizar(f, "CORRECCION_SOLICITADA", puerto, now), "Corrección pendiente bloquea");
        test(AutorizacionPolicy.superaPlan(new Bitacora(1L, 20, 26, 24, 9, "Sin novedad", "", "SIMULACION"),
                p), "Desviación de tiempo real respecto del plan");
        test(!AutorizacionPolicy.superaPlan(new Bitacora(2L, null, null, null, null, "No realizó inmersión",
                "", "SIMULACION"), p), "Sin inmersión no inventa métricas");
        System.out.println("Total V2: " + n);
    }
}
