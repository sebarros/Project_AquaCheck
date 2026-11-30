package cl.aquacheck.api;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Controller
@Profile("!catalogo")
public class PanelController {
    private final CatalogoGateway catalogo;
    PanelController(CatalogoGateway catalogo) {
        this.catalogo = catalogo;
    }
    @GetMapping("/admin") public String panel() {
        return "forward:/admin/index.html";
    }
    @GetMapping("/api/v1/panel/buzos") @ResponseBody
    public ResponseEntity<List<Model.Buzo >> buzos() {
        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(catalogo.buzos());
    }
    @GetMapping("/api/v1/panel/centros") @ResponseBody
    public ResponseEntity<List<Model.Centro >> centros() {
        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(catalogo.centros());
    }
    @GetMapping("/api/v1/panel/empresas") @ResponseBody
    public List<String> empresas() {
        return BuzoFicha.EMPRESAS;
    }
    @PostMapping(value = "/api/v1/panel/buzos", consumes = "application/json") @ResponseBody @ResponseStatus(HttpStatus.CREATED)
    public Model.Buzo crearBuzo(@RequestHeader(value = "X-AquaCheck-Panel", required = false) String origen,
        @RequestBody Model.Buzo ficha) {
        verificarCabecera(origen);
        return catalogo.crearBuzo(ficha);
    }
    @PutMapping(value = "/api/v1/panel/buzos/{id}", consumes = "application/json") @ResponseBody
    public Model.Buzo editarBuzo(@RequestHeader(value = "X-AquaCheck-Panel", required = false) String origen,
        @PathVariable Long id, @RequestBody Model.Buzo ficha) {
        verificarCabecera(origen);
        return catalogo.editarBuzo(id, ficha);
    }
    @DeleteMapping("/api/v1/panel/buzos/{id}") @ResponseBody @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrarBuzo(@RequestHeader(value = "X-AquaCheck-Panel", required = false) String origen,
        @PathVariable Long id) {
        verificarCabecera(origen);
        catalogo.borrarBuzo(id);
    }
    private void verificarCabecera(String origen) {
        if (!"1".equals(origen))throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solicitud de panel no válida");
    }
}
