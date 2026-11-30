package cl.aquacheck.api;
import java.util.*;
import java.security.Principal;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
@RestController @Profile("!operaciones") @RequestMapping("/api/v1/usuarios")
public class CuentaController {
    private final CuentaService cuentas;
    CuentaController(CuentaService cuentas) {
        this.cuentas = cuentas;
    }
    @GetMapping public List<CuentaService.Perfil> listar() {
        return cuentas.listar();
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public CuentaService.Perfil crear(@RequestBody CuentaService.Cambio c,
        Principal p) {
        return cuentas.guardar(null, c, p.getName());
    }
    @PutMapping("/{id}") public CuentaService.Perfil editar(@PathVariable String id, @RequestBody CuentaService.Cambio c,
        Principal p) {
        return cuentas.guardar(id, c, p.getName());
    }
}
