package cl.aquacheck.api;

import java.time.Instant;
import java.util.*;
import static cl.aquacheck.api.Model.*;

public class CasosV3 {
    private static int n;

    private static void comprobar(boolean ok, String nombre) {
        if (!ok) throw new AssertionError(nombre);
        n++;
        System.out.println("OK: " + nombre);
    }

    public static void main(String[] args) {
        var plan = CasosV2.plan(List.of("EQUIPO_CONFIRMADO_V3"), 25, 30);
        var d = CasosV2.datos(plan, CasosV2.PS, List.of(), "Reparación de red pecera");
        comprobar(AutorizacionPolicy.validarPlan(d, CasosV2.B).isEmpty(), "Confirmación colectiva y dotación válida");
        comprobar(!AutorizacionPolicy.validarPlan(CasosV2.datos(CasosV2.plan(List.of(), 25, 30), CasosV2.PS,
                List.of(), d.tipoFaena()), CasosV2.B).isEmpty(), "Sin confirmación no se valida");
        comprobar(!AutorizacionPolicy.validarPlan(CasosV2.datos(plan, CasosV2.PS.subList(0, 2), List.of(),
                d.tipoFaena()), CasosV2.B).isEmpty(), "La confirmación colectiva no permite dotación insuficiente");
        var plantilla = Checklist.para(d);
        comprobar(plantilla.stream().mapToInt(t -> t.porBuzo() ? 3 : 1).sum() == 16, "16 verificaciones para tres buzos");
        comprobar(!plantilla.equals(Checklist.para(CasosV2.datos(plan, CasosV2.PS, List.of(), "Extracción de mortalidad"))),
            "Controles específicos según tarea");
        comprobar(Checklist.para(CasosV2.datos(CasosV2.plan(CasosV2.N, 25, 30), CasosV2.PS, List.of(),
                d.tipoFaena())).stream().mapToInt(t -> t.porBuzo()?3:1).sum() == 27, "Plantilla histórica V2 conservada");
        var fotos = new ArrayList<Evidencia>();
        var items = new ArrayList<Item>();
        var id = UUID.randomUUID();
        var ahora = Instant.now();
        for (var t : plantilla) {
            for (Long pid : t.porBuzo()?List.of(1L, 2L, 3L):Collections.<Long>singletonList(null)) {
                var foto = UUID.randomUUID();
                items.add(new Item(pid, t.nombre(), Estado.CUMPLE, "", foto));
                fotos.add(new Evidencia(foto, id, null, t.nombre(), pid, ahora, "supervisor", "REGISTRADA",
                        "image/jpeg", null, ""));
            }
        }
        for (var e : Equipo.values()) fotos.add(new Evidencia(UUID.randomUUID(), id, e, null, null, ahora,
                "supervisor", "REGISTRADA", "image/jpeg", null, ""));
        for (var nombre : List.of("Equipo de buceo", "Buzos equipados", "Check pre-buceo firmado")) fotos.add(new Evidencia(UUID.randomUUID(),
                id, null, nombre, null, ahora, "supervisor", "REGISTRADA", "image/jpeg", null, ""));
        d = CasosV2.datos(plan, CasosV2.PS, items, d.tipoFaena());
        var evaluacion = CasosReglas.R.evaluar(d, CasosV2.B, fotos);
        comprobar(evaluacion.aprobado(), "Checklist completo y evaluación favorable");
        var sinCompresor = items.stream().filter(i -> !i.nombre().startsWith("Compresor operativo,")).toList();
        comprobar(!CasosReglas.R.evaluar(CasosV2.datos(plan, CasosV2.PS, sinCompresor, d.tipoFaena()),
                CasosV2.B, fotos).aprobado(), "Grupo crítico faltante bloquea");
        var critico = items.stream().filter(i -> i.nombre().startsWith("Compresor operativo,")).findFirst().orElseThrow();
        var falla = items.stream().map(i -> i.equals(critico)?new Item(i.participanteId(), i.nombre(),
                Estado.NO_CUMPLE, "Hallazgo registrado", i.evidenciaId()):i).toList();
        comprobar(CasosReglas.R.evaluar(CasosV2.datos(plan, CasosV2.PS, falla, d.tipoFaena()), CasosV2.B,
                fotos).resultado() == Resultado.REQUIERE_REVISION, "Falla crítica del grupo bloquea");
        comprobar(!CasosReglas.R.evaluar(d, CasosV2.B, fotos.stream().filter(x -> !Objects.equals(x.id(),
                critico.evidenciaId())).toList()).aprobado(), "Foto de grupo crítico obligatoria");
        for (var equipo:Equipo.values()) comprobar(!CasosReglas.R.evaluar(d, CasosV2.B, fotos.stream().filter(x -> x.equipo() != equipo).toList()).aprobado(),
            "Evidencia obligatoria: " + equipo);
        var sinEntender = new DatosFaena(d.centroId(), d.empresaBuceo(), d.supervisorBuceo(), d.profundidad(),
            d.tipoFaena(), false, true, d.pasos(), d.participantes(), d.items(), plan);
        comprobar(!CasosReglas.R.evaluar(sinEntender, CasosV2.B, fotos).aprobado(), "Comprensión del equipo obligatoria");
        var sinPermisos = new DatosFaena(d.centroId(), d.empresaBuceo(), d.supervisorBuceo(), d.profundidad(),
            d.tipoFaena(), true, false, d.pasos(), d.participantes(), d.items(), plan);
        comprobar(!CasosReglas.R.evaluar(sinPermisos, CasosV2.B, fotos).aprobado(), "Permisos obligatorios");
        var f = new Faena(id, 1L, d, "supervisor", ahora, false, evaluacion, null, List.of());
        comprobar(!AutorizacionPolicy.autorizar(f, "ENVIADA", null, ahora), "Sin verificación portuaria no hay autorización");
        System.out.println("Total V3: " + n);
    }
}
