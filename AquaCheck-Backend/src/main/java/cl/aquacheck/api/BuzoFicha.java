package cl.aquacheck.api;

import java.util.List;
import java.util.Objects;
import static cl.aquacheck.api.Model.Buzo;

final class BuzoFicha {
    static final List<String> EMPRESAS = List.of("Buceo Austral Ltda.", "Servicios Submarinos del Sur",
        "Marítima Seno Reloncaví");
    private BuzoFicha() {}

    static boolean completa(Buzo b) {
        return b != null && b.nombre() != null && b.nombre().strip().length() >= 5 && b.nombre().length() <= 120
        && b.empresa() != null && !b.empresa().isBlank() && b.categoria() != null
        && Reglas.rango(b.edad(), 18, 70) && Reglas.rango(b.notaEscuela(), 0, 100)
        && b.examenVigente() != null && b.testEsfuerzo() != null
        && b.imc() != null && Double.isFinite(b.imc()) && b.imc() > 0
        && (b.restriccion() == null || b.restriccion().length() <= 500);
    }
    static boolean mismaIdentidad(Buzo anterior, Buzo nuevo) {
        return nuevo != null && Objects.equals(anterior.nombre(), nuevo.nombre()) && Objects.equals(anterior.empresa(),
            nuevo.empresa());
    }
    static boolean duplicado(List<Buzo> fichas, Buzo nuevo, Long excluido) {
        return fichas.stream().anyMatch(b -> !Objects.equals(b.id(), excluido)
            && b.nombre().strip().equalsIgnoreCase(nuevo.nombre().strip())
            && b.empresa().equalsIgnoreCase(nuevo.empresa()));
    }
    static boolean utilizado(Model.Faena f, Long id) {
        var d = f.datos();
        return (d != null && (Reglas.lista(d.participantes()).stream().filter(Objects::nonNull).anyMatch(x -> Objects.equals(x.buzoId(),
                id))
                || Reglas.lista(d.items()).stream().filter(Objects::nonNull).anyMatch(x -> Objects.equals(x.participanteId(),
                id))))
        || Reglas.lista(f.bitacoras()).stream().filter(Objects::nonNull).anyMatch(x -> Objects.equals(x.buzoId(),
                id));
    }
    static Buzo normalizar(Long id, Buzo b) {
        return new Buzo(id, b.nombre().strip(), b.categoria(), b.empresa(), b.edad(), b.examenVigente(),
            b.testEsfuerzo(), b.notaEscuela(), b.restriccion() == null ? "" : b.restriccion().strip(),
            b.imc());
    }
}
