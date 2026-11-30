package cl.aquacheck.api;
import java.time.Instant;
import java.util.*;
import static cl.aquacheck.api.Model.*;
import static cl.aquacheck.api.CasosReglas.*;
public class CasosRevision {
    static Faena faena(Resultado r, boolean cerrada) {
        return new Faena(FAENA, 1L, datos(PS, ITEMS), "supervisor", Instant.now(), cerrada, r == null?null:new Evaluacion(r,
                cerrada, List.of()), null, List.of());
    }
    public static void main(String[] args) {
        var f = faena(Resultado.OBSERVADO, false);
        comprobar(RevisionPolicy.visible("JEFE_CENTRO", "jefe", 1, f), "Jefe del centro asignado puede consultar");
        comprobar(!RevisionPolicy.visible("JEFE_CENTRO", "jefe", 2, f), "Jefe de otro centro no puede consultar");
        comprobar(RevisionPolicy.visible("ADMIN", "admin", 2, f), "Admin puede consultar todos los centros");
        comprobar(RevisionPolicy.visible("SUPERVISOR", "supervisor", 2, f), "Supervisor propietario");
        comprobar(!RevisionPolicy.visible("SUPERVISOR", "otro", 1, f), "Supervisor ajeno denegado");
        comprobar(!RevisionPolicy.visible("OTRO", "supervisor", 1, f), "Rol desconocido denegado");
        comprobar(RevisionPolicy.estado(f, "").equals("PENDIENTE_REVISION"), "Amarillo pendiente");
        comprobar(RevisionPolicy.estado(f, "CORRECCION_SOLICITADA").equals("CORRECCION_SOLICITADA"), "Solicitud persistente");
        comprobar(RevisionPolicy.estado(f, "REEVALUADA").equals("PENDIENTE_REVISION"), "Reevaluación amarilla vuelve a revisión");
        comprobar(RevisionPolicy.corregible(f, "CORRECCION_SOLICITADA"), "Corrección amarilla solicitada");
        comprobar(!RevisionPolicy.corregible(f, ""), "Corrección sin solicitud denegada");
        comprobar(!RevisionPolicy.corregible(faena(Resultado.REQUIERE_REVISION, false), "CORRECCION_SOLICITADA"),
            "Rojo no corregible por este flujo");
        comprobar(RevisionPolicy.estado(faena(Resultado.REQUIERE_REVISION, false), "").equals("BLOQUEADA"),
            "Estado rojo");
        comprobar(RevisionPolicy.estado(faena(null, false), "").equals("EN_PROCESO"), "Borrador");
        comprobar(RevisionPolicy.estado(faena(Resultado.CUMPLE, true), "").equals("CONFORME"), "Conforme");
        comprobar(!RevisionPolicy.corregible(faena(Resultado.CUMPLE, true), "CORRECCION_SOLICITADA"),
            "Cerrada inmutable");
        var i = ITEMS.stream().filter(x -> x.nombre().equals("Máscara facial con comunicaciones")).findFirst().orElseThrow();
        var a = new Item(i.participanteId(), i.nombre(), Estado.OBSERVADO, "Observación inicial", i.evidenciaId());
        var c = new Item(i.participanteId(), i.nombre(), Estado.CUMPLE, "Corregido en simulación", i.evidenciaId());
        comprobar(RevisionPolicy.itemCorregible(a, c), "Corrección no crítica documentada");
        comprobar(!RevisionPolicy.itemCorregible(a, new Item(c.participanteId(), c.nombre(), c.estado(),
                c.observacion(), UUID.randomUUID())), "No sustituye evidencia");
        comprobar(!RevisionPolicy.itemCorregible(a, new Item(c.participanteId(), c.nombre(), c.estado(),
                "", c.evidenciaId())), "No permite comentario vacío");
        var crit = new Item(1L, "Regulador", Estado.NO_CUMPLE, "Falla crítica", UUID.randomUUID());
        comprobar(!RevisionPolicy.itemCorregible(crit, new Item(crit.participanteId(), crit.nombre(),
                Estado.CUMPLE, "Corregido", crit.evidenciaId())), "No permite corregir crítico por marcado");
        var prev = ITEMS.stream().map(x -> x.equals(i)?a:x).toList();
        var next = ITEMS.stream().map(x -> x.equals(i)?c:x).toList();
        comprobar(R.evaluar(datos(PS, prev), BUZOS, FOTOS).resultado() == Resultado.OBSERVADO, "Observación genera amarillo");
        comprobar(R.evaluar(datos(PS, next), BUZOS, FOTOS).aprobado(), "Reevaluación completa sin incumplimientos genera verde");
        comprobar(!R.evaluar(datos(PS, next), BUZOS, FOTOS.stream().filter(x -> x.equipo() != Equipo.MALETA).toList()).aprobado(),
            "Reevaluación no omite foto obligatoria");
    }
}
