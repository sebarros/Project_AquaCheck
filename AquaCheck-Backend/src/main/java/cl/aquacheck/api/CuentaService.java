package cl.aquacheck.api;
import java.util.*;
import java.time.Instant;
import java.security.Principal;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static cl.aquacheck.api.CatalogoController.exigir;
@Service
class CuentaService {
    static final Set<String> RESERVADOS = Set.of("supervisor", "admin", "jefe");
    record Perfil(String usuario, String nombre, String rol, Long centroId, boolean activo) implements Principal {
        @com.fasterxml.jackson.annotation.JsonIgnore public String getName() { return usuario;
        }
    }
    record Cuenta(Perfil perfil, String hash) {}
    record Cambio(String usuario, String nombre, String rol, Long centroId, Boolean activo, String clave) {}
    record Evento(String usuario, String accion, String responsable, Instant fecha) {}
    private final DatosService db;
    private final BCryptPasswordEncoder encoder;
    CuentaService(DatosService db, BCryptPasswordEncoder encoder) {
        this.db = db;
        this.encoder = encoder;
    }
    List<Perfil> listar() {
        return db.todos("cuenta", Cuenta.class).stream().map(Cuenta::perfil).toList();
    }
    Perfil autenticar(String usuario, String clave) {
        if (!db.existe("cuenta", usuario))return null;
        var c = db.obtener("cuenta", usuario, Cuenta.class);
        return c.perfil().activo() && encoder.matches(clave, c.hash())?c.perfil():null;
    }
    @org.springframework.transaction.annotation.Transactional synchronized Perfil guardar(String id, Cambio req,
        String responsable) {
        var usuario = id == null?Objects.toString(req.usuario(), "").strip().toLowerCase(Locale.ROOT):id;
        exigir(usuario.matches("[a-z0-9._-]{3,40}") && !RESERVADOS.contains(usuario), "Usuario inválido o reservado");
        var anterior = db.existe("cuenta", usuario)?db.obtener("cuenta", usuario, Cuenta.class):null;
        if (id == null && anterior != null)throw new ResponseStatusException(HttpStatus.CONFLICT, "Usuario existente");
        if (id != null && anterior == null)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        exigir(req.nombre() != null && req.nombre().strip().length() >= 5 && req.nombre().length() <= 120 && Set.of("SUPERVISOR",
                "JEFE_CENTRO", "ADMIN").contains(Objects.toString(req.rol(), "")), "Nombre y rol obligatorios");
        exigir(!"JEFE_CENTRO".equals(req.rol()) || req.centroId() != null && db.existe("centro", req.centroId()),
            "Asigna un centro existente al jefe");
        var clave = Objects.toString(req.clave(), "");
        exigir(anterior != null && clave.isEmpty() || clave.length() >= 8 && clave.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72,
            "Contraseña de 8 a 72 bytes");
        var perfil = new Perfil(usuario, req.nombre().strip(), req.rol(), "JEFE_CENTRO".equals(req.rol())?req.centroId():null,
            req.activo() == null || req.activo());
        db.guardar("cuenta", usuario, null, new Cuenta(perfil, clave.isEmpty()?anterior.hash():encoder.encode(clave)),
            null);
        db.guardar("cuenta_evento", UUID.randomUUID(), null, new Evento(usuario, anterior == null?"CREADA":"ACTUALIZADA",
                responsable, Instant.now()), null);
        return perfil;
    }
}
