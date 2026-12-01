package cl.aquacheck.api;
import java.time.Instant;
import static cl.aquacheck.api.AutorizacionPolicy.*;

/** Casos ejecutables también sin Spring ni dependencias externas. */
public final class CasosPuerto {
    static int n;
    static void comprobar(boolean condicion, String caso) {
        if (!condicion) throw new AssertionError(caso);
        n++;
        System.out.println("OK: " + caso);
    }
    public static void main(String[] args) {
        var ahora = Instant.parse("2026-11-30T12:00:00Z");
        comprobar(impedimentoPuerto(null, 2L, ahora) != null, "Sin registro no autoriza");
        comprobar(!referenciaValida(null), "Sin referencia no hay declaración");
        comprobar(!referenciaValida("   "), "Referencia vacía no válida");
        comprobar(!referenciaValida("x".repeat(1001)), "Referencia demasiado larga");
        comprobar(referenciaValida("SITPORT: consulta simulada"), "Referencia documentada válida");
        try { declaracion(2L, "", "jefe", ahora); throw new AssertionError("Debía rechazar una declaración vacía"); }
        catch (IllegalArgumentException e) { comprobar(true, "Declaración vacía rechazada"); }
        var p = declaracion(2L, "  SITPORT: prueba simulada  ", "jefe", ahora);
        comprobar(p.centroId() == 2L && p.responsable().equals("jefe") && p.fecha().equals(ahora) && p.motivo().equals("SITPORT: prueba simulada"), "Declaración conserva centro, responsable, referencia y hora");
        comprobar(puertoVigente(p, ahora) && impedimentoPuerto(p, 2L, ahora) == null, "Declaración vigente");
        comprobar(impedimentoPuerto(p, 3L, ahora) != null, "No autoriza otro centro");
        comprobar(impedimentoPuerto(p, 2L, ahora.plusSeconds(14400)) != null, "Verificación vence exactamente a las cuatro horas");
        comprobar(impedimentoPuerto(p, 2L, ahora.minusSeconds(1)) != null, "No admite fecha futura");
        comprobar(impedimentoPuerto(new Puerto(2L, "DESCONOCIDO", "", "jefe", ahora), 2L, ahora) != null, "Estado desconocido bloquea");
        comprobar(impedimentoPuerto(new Puerto(2L, "RESTRINGIDO", "", "jefe", ahora), 2L, ahora).contains("restricción"), "Estado restringido bloquea con motivo específico");
        comprobar(impedimentoPuerto(new Puerto(2L, "SIN_RESTRICCION", "", "jefe", null), 2L, ahora) != null, "Fecha ausente bloquea");
        System.out.println("Total puerto: " + n);
    }
}
