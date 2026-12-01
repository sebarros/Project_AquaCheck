package cl.aquacheck.api;
import static cl.aquacheck.api.CatalogoController.exigir;
import java.time.Instant;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.context.annotation.Profile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@RestController @Profile("!catalogo") @RequestMapping("/api/v1/puertos")
public class PuertoController {
    private final DatosService db;
    private final long centro;
    private final CatalogoGateway catalogo;
    PuertoController(DatosService db, CatalogoGateway catalogo, @Value("${aquacheck.jefe.centro:2}") long centro) {
        this.db = db;
        this.catalogo = catalogo;
        this.centro = centro;
    }
    public record Cambio(String estado, String motivo) {}
    @GetMapping("/{id}") public AutorizacionPolicy.Puerto ver(@PathVariable Long id, Authentication a) {
        if (a.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_JEFE_CENTRO")) && id != AccesoFaena.centroDe(a,
                centro))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return db.existe("puerto", id)?db.obtener("puerto", id, AutorizacionPolicy.Puerto.class):new AutorizacionPolicy.Puerto(id,
            "DESCONOCIDO", "Sin verificación registrada", null, null);
    }
    @PostMapping("/{id}") @org.springframework.transaction.annotation.Transactional public AutorizacionPolicy.Puerto cambiar(@PathVariable Long id,
        @RequestBody Cambio c, Authentication p, @RequestHeader(value = "X-AquaCheck-Panel", required = false) String origen) {
        boolean admin = p.getAuthorities().stream().anyMatch(x -> x.getAuthority().equals("ROLE_ADMIN"));
        if (admin && !"1".equals(origen)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (!admin && id != AccesoFaena.centroDe(p, centro))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        exigir(catalogo.centros().stream().anyMatch(x -> Objects.equals(x.id(), id)), "Centro inexistente");
        exigir(Set.of("SIN_RESTRICCION", "RESTRINGIDO", "DESCONOCIDO").contains(Objects.toString(c.estado(),
                "")) && c.motivo() != null && c.motivo().strip().length() >= 8 && c.motivo().length() <= 1000,
            "Estado y referencia de consulta SITPORT obligatorios");
        var r = new AutorizacionPolicy.Puerto(id, c.estado(), c.motivo().strip(), p.getName(), Instant.now());
        db.guardar("puerto_evento", UUID.randomUUID(), null, r, null);
        return db.guardar("puerto", id, null, r, null);
    }
}
