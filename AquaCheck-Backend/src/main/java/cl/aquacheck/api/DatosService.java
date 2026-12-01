package cl.aquacheck.api;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@Service
@org.springframework.transaction.annotation.Transactional
public class DatosService {
    private final RegistroRepository repo;
    private final ObjectMapper mapper;
    DatosService(RegistroRepository repo, ObjectMapper mapper) {
        this.repo = repo;
        this.mapper = mapper;
    }
    private String clave(String tipo, Object id) { return tipo + ":" + id;
    }
    Registro fila(String tipo, Object id) {
        return repo.findById(clave(tipo, id)).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                tipo + " no encontrado"));
    }
    <T> T leer(Registro r, Class<T> c) { return leerContenido(r.contenido, c); }
    private <T> T leerContenido(String contenido, Class<T> c) {
        try {
            return mapper.readValue(contenido, c);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
    <T> T obtener(String tipo, Object id, Class<T> c) {
        return leer(fila(tipo, id), c);
    }
    <T> T bloquear(String tipo, Object id, Class<T> c) {
        return leer(repo.bloquear(clave(tipo, id)).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                tipo + " no encontrado")), c);
    }
    <T> List<T> todos(String tipo, Class<T> c) {
        return repo.contenidosPorTipo(tipo).stream().map(r -> leerContenido(r, c)).toList();
    }
    <T> List<T> asociados(String tipo, UUID id, Class<T> c) {
        return repo.contenidosAsociados(tipo, id.toString()).stream().map(r -> leerContenido(r, c)).toList();
    }
    <T> T guardar(String tipo, Object id, UUID faena, T dato, byte[] foto) {
        try {
            repo.save(new Registro(clave(tipo, id), tipo, faena == null?null:faena.toString(), mapper.writeValueAsString(dato),
                    foto));
            return dato;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
    boolean existe(String tipo, Object id) {
        return repo.existsById(clave(tipo, id));
    }
    void borrar(String tipo, Object id) {
        repo.delete(fila(tipo, id));
    }
}
