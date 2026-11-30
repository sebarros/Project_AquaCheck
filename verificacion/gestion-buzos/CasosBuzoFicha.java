package cl.aquacheck.api;
import static cl.aquacheck.api.Model.*;
import java.util.List;
public class CasosBuzoFicha {
    static int n = 0;
    static String e = BuzoFicha.EMPRESAS.getFirst();
    static Buzo b(Long id, String nom, Integer edad, Integer nota, Double imc, Boolean ex, Boolean test,
        String restr) {
        return new Buzo(id, nom, Categoria.BASICO, e, edad, ex, test, nota, restr, imc);
    }
    static void check(String nombre, boolean ok) {
        if (!ok)throw new AssertionError(nombre);
        n++;
        System.out.println("OK " + nombre);
    }
    public static void main(String[] args) {
        var original = b(1L, "Buzo simulado", 35, 90, 24.0, true, false, "");
        var editado = b(1L, "Buzo simulado", 52, 0, 35.0, false, false, "Restricción");
        var duplicado = b(null, "  BUZO SIMULADO  ", 35, 90, 24.0, true, false, "");
        check("Ficha válida", BuzoFicha.completa(original));
        check("Ficha no apta se puede registrar sin autorizar", BuzoFicha.completa(editado));
        check("Rechaza ficha nula", !BuzoFicha.completa(null));
        check("Nombre corto", !BuzoFicha.completa(b(null, "ABC", 35, 90, 24.0, true, false, "")));
        check("Edad menor", !BuzoFicha.completa(b(null, "Buzo simulado", 17, 90, 24.0, true, false, "")));
        check("Edad mayor", !BuzoFicha.completa(b(null, "Buzo simulado", 71, 90, 24.0, true, false, "")));
        check("Puntaje negativo", !BuzoFicha.completa(b(null, "Buzo simulado", 35, -1, 24.0, true, false,
                "")));
        check("Puntaje superior", !BuzoFicha.completa(b(null, "Buzo simulado", 35, 101, 24.0, true, false,
                "")));
        check("IMC cero", !BuzoFicha.completa(b(null, "Buzo simulado", 35, 90, 0.0, true, false, "")));
        check("IMC no finito", !BuzoFicha.completa(b(null, "Buzo simulado", 35, 90, Double.POSITIVE_INFINITY,
                true, false, "")));
        check("Examen omitido", !BuzoFicha.completa(b(null, "Buzo simulado", 35, 90, 24.0, null, false,
                "")));
        check("Test omitido", !BuzoFicha.completa(b(null, "Buzo simulado", 35, 90, 24.0, true, null, "")));
        check("Restricción extensa", !BuzoFicha.completa(b(null, "Buzo simulado", 35, 90, 24.0, true,
                false, "a".repeat(501))));
        check("Identidad estable al editar", BuzoFicha.mismaIdentidad(original, editado));
        check("Nombre modificado rechazado", !BuzoFicha.mismaIdentidad(original, duplicado));
        check("Duplicado ignorando espacios y mayúsculas", BuzoFicha.duplicado(List.of(original), duplicado,
                null));
        check("No confunde edición con duplicado", !BuzoFicha.duplicado(List.of(original), editado, 1L));
        check("Nombre normalizado", BuzoFicha.normalizar(2L, duplicado).nombre().equals("BUZO SIMULADO"));
        check("ID asignado por servidor", BuzoFicha.normalizar(2L, duplicado).id() == 2L);
        System.out.println(n + "/" + n + " comprobaciones superadas");
    }
}
