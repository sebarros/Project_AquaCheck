package cl.aquacheck.api;
import static cl.aquacheck.api.Model.*;
import static cl.aquacheck.api.Reglas.*;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@org.springframework.context.annotation.Profile("!operaciones")
@RestController
@RequestMapping("/api/v1")
public class CatalogoController {
    private final DatosService db;
    private final org.springframework.core.env.Environment env;
    CatalogoController(DatosService db, org.springframework.core.env.Environment env) {
        this.db = db;
        this.env = env;
    }
    private List<Faena> faenas() {
        if (!env.matchesProfiles("catalogo"))return db.todos("faena", Faena.class);
        try {
            var r = org.springframework.web.client.RestClient.builder().baseUrl(env.getProperty("OPERACIONES_URL",
                    "http://localhost:8080")).defaultHeaders(h -> h.setBasicAuth("admin", env.getRequiredProperty("aquacheck.admin.password"))).build().get().uri("/api/v1/faenas").retrieve().body(Faena[].class);
            if (r == null)throw new IllegalStateException();
            return Arrays.asList(r);
        }
        catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo comprobar uso en faenas");
        }
    }
    static void exigir(boolean ok, String mensaje) {
        if (!ok)throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }
    @GetMapping("/sesion") public Map<String, String> sesion(Authentication a) {
        if (a.getPrincipal() instanceof CuentaService.Perfil p)return Map.of("usuario", p.usuario(), "nombre",
            p.nombre(), "rol", p.rol(), "centroId", Objects.toString(p.centroId(), ""));
        String rol = a.getAuthorities().stream().map(x -> x.getAuthority().replace("ROLE_", "")).findFirst().orElseThrow();
        return Map.of("usuario", a.getName(), "nombre", switch (rol) {
            case "ADMIN" -> "Carolina Muñoz";
            case "JEFE_CENTRO" -> "Camila Vargas";
            default -> "Rodrigo Soto";
            }, "rol", rol, "centroId", rol.equals("JEFE_CENTRO")?env.getProperty("aquacheck.jefe.centro",
                "2"):"");
    }
    @GetMapping("/centros") public List<Centro> centros() {
        return db.todos("centro", Centro.class);
    }
    @GetMapping("/centros/{id}") public Centro centro(@PathVariable Long id) {
        return db.obtener("centro", id, Centro.class);
    }
    @PostMapping("/centros") @ResponseStatus(HttpStatus.CREATED) public synchronized Centro crearCentro(@RequestBody Centro c) {
        long id = centros().stream().mapToLong(Centro::id).max().orElse(0) + 1;
        return guardarCentro(id, c);
    }
    @PutMapping("/centros/{id}") public Centro editarCentro(@PathVariable Long id, @RequestBody Centro c) {
        centro(id);
        return guardarCentro(id, c);
    }
    private Centro guardarCentro(Long id, Centro c) {
        exigir(texto(c.nombre()), "Nombre obligatorio");
        return db.guardar("centro", id, null, new Centro(id, c.nombre().strip(), texto(c.region())?c.region().strip():null),
            null);
    }
    @DeleteMapping("/centros/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void borrarCentro(@PathVariable Long id) {
        exigir(faenas().stream().noneMatch(f -> Objects.equals(f.datos().centroId(), id)), "Centro utilizado en faena");
        db.borrar("centro", id);
    }
    record BajaBuzo(Long id, String nombre, String empresa) {}
    @GetMapping("/buzos") public List<Buzo> buzos(@RequestParam(required = false) String buscar) {
        return db.todos("buzo", Buzo.class).stream().filter(b -> buscar == null || b.nombre().toLowerCase(Locale.ROOT).contains(buscar.toLowerCase(Locale.ROOT))).toList();
    }
    @GetMapping("/buzos/{id}") public Buzo buzo(@PathVariable Long id) {
        return db.obtener("buzo", id, Buzo.class);
    }
    @PostMapping("/buzos") @ResponseStatus(HttpStatus.CREATED) public synchronized Buzo crearBuzo(@RequestBody Buzo b) {
        exigir(BuzoFicha.completa(b), "Ficha incompleta");
        exigir(BuzoFicha.EMPRESAS.contains(b.empresa()), "Empresa no registrada en catálogo");
        var fichas = buzos(null);
        if (BuzoFicha.duplicado(fichas, b, null)) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Ya existe un buzo con ese nombre y empresa");
        var bajas = db.todos("buzo_baja", BajaBuzo.class);
        if (bajas.stream().anyMatch(x -> x.nombre().strip().equalsIgnoreCase(b.nombre().strip()) && x.empresa().equalsIgnoreCase(b.empresa()))) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Identidad de buzo retirada del catálogo");
        long id = Math.max(fichas.stream().mapToLong(Buzo::id).max().orElse(0), bajas.stream().mapToLong(BajaBuzo::id).max().orElse(0)) + 1;
        return guardarBuzo(id, b);
    }
    @PutMapping("/buzos/{id}") public synchronized Buzo editarBuzo(@PathVariable Long id, @RequestBody Buzo b) {
        Buzo anterior = buzo(id);
        exigir(BuzoFicha.completa(b), "Ficha incompleta");
        if (!BuzoFicha.mismaIdentidad(anterior, b)) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Nombre y empresa identifican al buzo en los registros Android");
        return db.guardar("buzo", id, null, new Buzo(id, anterior.nombre(), b.categoria(), anterior.empresa(),
                b.edad(), b.examenVigente(), b.testEsfuerzo(), b.notaEscuela(), b.restriccion() == null?"":b.restriccion().strip(),
                b.imc()), null);
    }
    private Buzo guardarBuzo(Long id, Buzo b) {
        return db.guardar("buzo", id, null, BuzoFicha.normalizar(id, b), null);
    }
    @DeleteMapping("/buzos/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    @org.springframework.transaction.annotation.Transactional
    public synchronized void borrarBuzo(@PathVariable Long id) {
        var b = buzo(id);
        if (faenas().stream().anyMatch(f -> BuzoFicha.utilizado(f, id)))throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Buzo utilizado en faena; se conserva su ficha para el historial");
        db.guardar("buzo_baja", id, null, new BajaBuzo(id, b.nombre(), b.empresa()), null);
        db.borrar("buzo", id);
    }
    @GetMapping("/catalogos") public Map<String, Object> catalogos() {
        return Map.of("empresasBuceo", BuzoFicha.EMPRESAS, "tiposFaena", List.of("Reparación de red pecera",
                "Cambio de red lobera", "Extracción de mortalidad", "Inspección y mantención de estructuras",
                "Otra faena crítica de buceo"), "checklist", Checklist.ITEMS, "equipos", Equipo.values());
    }
}
@Configuration
@org.springframework.context.annotation.Profile("!operaciones")
class DatosIniciales {
    @Bean ApplicationRunner inicializar(DatosService db) {
        return args -> {
            if (db.todos("centro", Centro.class).isEmpty()) {
                long i = 0;
                for (String n:List.of("Centro Calbuco", "Centro Puerto Montt", "Centro Chiloé")) {
                    i++;
                    db.guardar("centro", i, null, new Centro(i, n, "Los Lagos"), null);
                }
            }
            if (db.todos("buzo", Buzo.class).isEmpty() && db.todos("buzo_baja", CatalogoController.BajaBuzo.class).isEmpty()) {
                var buzos = List.of(new Buzo(1L, "Marcelo Andrade", Categoria.INTERMEDIO, "Buceo Austral Ltda.",
                        34, true, false, 92, "", 23.5), new Buzo(2L, "Cristian Oyarzún", Categoria.INTERMEDIO,
                        "Buceo Austral Ltda.", 41, true, false, 85, "", 24.0), new Buzo(3L, "Pablo Vargas",
                        Categoria.BASICO, "Buceo Austral Ltda.", 27, true, false, 78, "", 23.0), new Buzo(4L,
                        "Jorge Almonacid", Categoria.PROFESIONAL, "Servicios Submarinos del Sur", 48,
                        true, true, 97, "", 25.0), new Buzo(5L, "Felipe Navarro", Categoria.INTERMEDIO,
                        "Servicios Submarinos del Sur", 52, true, false, 80, "", 24.0), new Buzo(6L, "Sebastián Cárdenas",
                        Categoria.INTERMEDIO, "Servicios Submarinos del Sur", 30, false, false, 88, "",
                        23.0), new Buzo(7L, "Diego Mansilla", Categoria.BASICO, "Marítima Seno Reloncaví",
                        24, true, false, 60, "", 22.0), new Buzo(8L, "Raúl Ñancupil", Categoria.INTERMEDIO,
                        "Marítima Seno Reloncaví", 38, true, false, 90, "Restricción simulada", 24.0));
                for (var b:buzos)db.guardar("buzo", b.id(), null, b, null);
            }
        };
    }
}
