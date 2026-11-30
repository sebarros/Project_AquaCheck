package cl.aquacheck.api;
import static cl.aquacheck.api.Model.*;
import java.security.Principal;
import java.time.Instant;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
@org.springframework.context.annotation.Profile("!catalogo")
@RestController
@RequestMapping("/api/v1/alertas")
public class AlertaController {
    private final DatosService db;
    private final AccesoFaena acceso;
    AlertaController(DatosService db, AccesoFaena acceso) {
        this.db = db;
        this.acceso = acceso;
    }
    @GetMapping public List<Alerta> listar() {
        return db.todos("alerta", Alerta.class).stream().filter(a -> acceso.visible(db.obtener("faena",
                a.faenaId(), Faena.class))).toList();
    }
    @PutMapping("/{id}/revision") @Transactional public Alerta revisar(@PathVariable UUID id, Principal p) {
        var a = db.bloquear("alerta", id, Alerta.class);
        acceso.exigir(db.obtener("faena", a.faenaId(), Faena.class));
        if ("REVISADA".equals(a.estado()))return a;
        return db.guardar("alerta", id, a.faenaId(), new Alerta(a.id(), a.faenaId(), a.motivo(), a.fecha(),
                a.responsable(), "REVISADA", Instant.now(), p.getName()), null);
    }
}
