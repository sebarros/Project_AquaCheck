package cl.aquacheck.api;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.http.ResponseEntity;
import java.util.List;

@Controller
@Profile("!catalogo")
public class PanelController {
    private final CatalogoGateway catalogo;
    PanelController(CatalogoGateway catalogo) { this.catalogo = catalogo; }
    @GetMapping("/admin") public String panel() { return "forward:/admin/index.html"; }
    @GetMapping("/api/v1/panel/buzos") @ResponseBody
    public ResponseEntity<List<Model.Buzo>> buzos() { return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(catalogo.buzos()); }
    @GetMapping("/api/v1/panel/centros") @ResponseBody
    public ResponseEntity<List<Model.Centro>> centros() { return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(catalogo.centros()); }
}
