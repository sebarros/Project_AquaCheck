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
    AlertaController(DatosService db){this.db=db;}
    @GetMapping public List<Alerta> listar(){return db.todos("alerta",Alerta.class);}
    @PutMapping("/{id}/revision") @Transactional public Alerta revisar(@PathVariable UUID id,Principal p){var a=db.bloquear("alerta",id,Alerta.class);if("REVISADA".equals(a.estado()))return a;return db.guardar("alerta",id,a.faenaId(),new Alerta(a.id(),a.faenaId(),a.motivo(),a.fecha(),a.responsable(),"REVISADA",Instant.now(),p.getName()),null);}
}
