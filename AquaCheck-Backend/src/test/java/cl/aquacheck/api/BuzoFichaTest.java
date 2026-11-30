package cl.aquacheck.api;

import org.junit.jupiter.api.Test;
import java.util.List;
import static cl.aquacheck.api.Model.*;
import static org.junit.jupiter.api.Assertions.*;

class BuzoFichaTest {
    private Buzo ficha(Long id, String nombre, String empresa, Integer edad, Integer nota, Double imc,
        Boolean examen, Boolean test, String restriccion) {
        return new Buzo(id, nombre, Categoria.INTERMEDIO, empresa, edad, examen, test, nota, restriccion,
            imc);
    }
    @Test void datosCompletosSinConfundirRegistroConAptitud() {
        assertTrue(BuzoFicha.completa(ficha(1L, "Buzo ficticio", BuzoFicha.EMPRESAS.getFirst(), 52, 20,
                33.0, false, false, "Restricción")));
        assertTrue(BuzoFicha.completa(ficha(1L, "Buzo ficticio", BuzoFicha.EMPRESAS.getFirst(), 18, 0,
                24.0, true, false, null)));
    }
    @Test void camposInvalidos() {
        String empresa = BuzoFicha.EMPRESAS.getFirst();
        assertFalse(BuzoFicha.completa(null));
        assertFalse(BuzoFicha.completa(ficha(null, "AB", empresa, 30, 90, 24.0, true, false, "")));
        assertFalse(BuzoFicha.completa(ficha(null, "Buzo ficticio", empresa, 17, 90, 24.0, true, false,
                "")));
        assertFalse(BuzoFicha.completa(ficha(null, "Buzo ficticio", empresa, 71, 90, 24.0, true, false,
                "")));
        assertFalse(BuzoFicha.completa(ficha(null, "Buzo ficticio", empresa, 30, 101, 24.0, true, false,
                "")));
        assertFalse(BuzoFicha.completa(ficha(null, "Buzo ficticio", empresa, 30, 90, Double.NaN, true,
                false, "")));
        assertFalse(BuzoFicha.completa(ficha(null, "Buzo ficticio", empresa, 30, 90, 0.0, true, false,
                "")));
        assertFalse(BuzoFicha.completa(ficha(null, "Buzo ficticio", empresa, 30, 90, 24.0, null, false,
                "")));
        assertFalse(BuzoFicha.completa(ficha(null, "Buzo ficticio", empresa, 30, 90, 24.0, true, null,
                "")));
    }
    @Test void identidadYDuplicados() {
        String empresa = BuzoFicha.EMPRESAS.getFirst();
        var anterior = ficha(1L, "Buzo ficticio", empresa, 30, 90, 24.0, true, false, "");
        var editado = ficha(1L, "Buzo ficticio", empresa, 31, 95, 25.0, true, true, "Cambio");
        var duplicado = ficha(null, "  BUZO FICTICIO  ", empresa, 30, 90, 24.0, true, false, "");
        assertTrue(BuzoFicha.mismaIdentidad(anterior, editado));
        assertFalse(BuzoFicha.mismaIdentidad(anterior, duplicado));
        assertTrue(BuzoFicha.duplicado(List.of(anterior), duplicado, null));
        assertFalse(BuzoFicha.duplicado(List.of(anterior), editado, 1L));
        assertEquals("BUZO FICTICIO", BuzoFicha.normalizar(2L, duplicado).nombre());
    }
    @Test void referenciasDeFaenaImpidenLaBaja() {
        var p = new Participante(7L, Funcion.OPERATIVO, false, null, null, null, null, null, null, false,
            false, false, false);
        var item = new Item(8L, "Ítem", Estado.CUMPLE, "", null);
        var bitacora = new Bitacora(9L, 10, 20, 10, 8, "Sin novedad", "", "SIMULACION");
        var d = new DatosFaena(2L, "Empresa", "Supervisor", 10, "Tarea", true, true, List.of(), List.of(p),
            List.of(item));
        var f = new Faena(java.util.UUID.randomUUID(), 0L, d, "supervisor", java.time.Instant.now(), false,
            null, null, List.of(bitacora));
        assertTrue(BuzoFicha.utilizado(f, 7L));
        assertTrue(BuzoFicha.utilizado(f, 8L));
        assertTrue(BuzoFicha.utilizado(f, 9L));
        assertFalse(BuzoFicha.utilizado(f, 10L));
    }
}
