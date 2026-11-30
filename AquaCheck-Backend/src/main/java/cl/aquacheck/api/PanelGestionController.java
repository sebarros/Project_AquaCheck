package cl.aquacheck.api;
import java.util.*;
import java.security.Principal;
import org.springframework.core.env.Environment;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@RestController @Profile("!catalogo") @RequestMapping("/api/v1/panel/gestion")
public class PanelGestionController {
    private final Environment env;
    private final CuentaService cuentas;
    private final DatosService db;
    private final org.springframework.beans.factory.ObjectProvider<CatalogoController> local;
    PanelGestionController(Environment env, CuentaService cuentas, DatosService db, org.springframework.beans.factory.ObjectProvider<CatalogoController> local) {
        this.env = env;
        this.cuentas = cuentas;
        this.db = db;
        this.local = local;
    }
    private RestClient catalogo() {
        return RestClient.builder().baseUrl(env.getProperty("CATALOGO_URL", "http://localhost:8081")).defaultHeaders(h -> h.setBasicAuth("admin",
                env.getRequiredProperty("aquacheck.admin.password"))).build();
    }
    private boolean remoto() {
        return env.matchesProfiles("operaciones");
    }
    private void cabecera(String s) {
        if (!"1".equals(s))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
    private <T> T ejecutar(java.util.function.Supplier<T> s) {
        try { return s.get();
        } catch (RestClientResponseException e) {
            throw new ResponseStatusException(e.getStatusCode(), "El catálogo rechazó la operación");
        } catch (org.springframework.web.client.RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catálogo no disponible");
        }
    }
    @GetMapping("/usuarios") public List<CuentaService.Perfil> usuarios() {
        return remoto()?ejecutar(() -> Arrays.asList(Objects.requireNonNull(catalogo().get().uri("/api/v1/usuarios").retrieve().body(CuentaService.Perfil[].class)))):cuentas.listar();
    }
    @PostMapping("/usuarios") public CuentaService.Perfil crear(@RequestHeader("X-AquaCheck-Panel") String h,
        @RequestBody CuentaService.Cambio c, Principal p) {
        cabecera(h);
        return remoto()?ejecutar(() -> catalogo().post().uri("/api/v1/usuarios").body(c).retrieve().body(CuentaService.Perfil.class)):cuentas.guardar(null,
            c, p.getName());
    }
    @PutMapping("/usuarios/{id}") public CuentaService.Perfil editar(@RequestHeader("X-AquaCheck-Panel") String h,
        @PathVariable String id, @RequestBody CuentaService.Cambio c, Principal p) {
        cabecera(h);
        return remoto()?ejecutar(() -> catalogo().put().uri("/api/v1/usuarios/{id}", id).body(c).retrieve().body(CuentaService.Perfil.class)):cuentas.guardar(id,
            c, p.getName());
    }
    @GetMapping("/centros") public List<Model.Centro> centros() {
        return remoto()?ejecutar(() -> Arrays.asList(Objects.requireNonNull(catalogo().get().uri("/api/v1/centros").retrieve().body(Model.Centro[].class)))):db.todos("centro",
            Model.Centro.class);
    }
    @PostMapping("/centros") public Model.Centro crearCentro(@RequestHeader("X-AquaCheck-Panel") String h,
        @RequestBody Model.Centro c) {
        cabecera(h);
        if (remoto())return ejecutar(() -> catalogo().post().uri("/api/v1/centros").body(c).retrieve().body(Model.Centro.class));
        return local.getObject().crearCentro(c);
    }
    @PutMapping("/centros/{id}") public Model.Centro editarCentro(@RequestHeader("X-AquaCheck-Panel") String h,
        @PathVariable Long id, @RequestBody Model.Centro c) {
        cabecera(h);
        if (remoto())return ejecutar(() -> catalogo().put().uri("/api/v1/centros/{id}", id).body(c).retrieve().body(Model.Centro.class));
        return local.getObject().editarCentro(id, c);
    }
}
