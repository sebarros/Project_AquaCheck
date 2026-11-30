package cl.aquacheck.api;
import static cl.aquacheck.api.Model.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

interface CatalogoGateway {
    List<Buzo> buzos();
    List<Centro> centros();
    Buzo crearBuzo(Buzo ficha);
    Buzo editarBuzo(Long id, Buzo ficha);
    void borrarBuzo(Long id);
    default Buzo buzo(Long id) {
        return buzos().stream().filter(b -> Objects.equals(b.id(), id)).findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Buzo no registrado"));
    }
}
@Configuration
@Profile("!catalogo")
class CatalogoConfig {
    @Bean @Profile("!operaciones") CatalogoGateway local(DatosService db, CatalogoController controlador) {
        return new CatalogoGateway() {
            public List<Buzo> buzos() {
                return db.todos("buzo", Buzo.class);
            }
            public List<Centro> centros() {
                return db.todos("centro", Centro.class);
            }
            public Buzo crearBuzo(Buzo ficha) {
                return controlador.crearBuzo(ficha);
            }
            public Buzo editarBuzo(Long id, Buzo ficha) {
                return controlador.editarBuzo(id, ficha);
            }
            public void borrarBuzo(Long id) {
                controlador.borrarBuzo(id);
            }
        };
    }
    @Bean @Profile("operaciones") CatalogoGateway remoto(@Value("${CATALOGO_URL:http://localhost:8081}") String url,
        @Value("${aquacheck.supervisor.password}") String clave, @Value("${aquacheck.admin.password}") String claveAdmin) {
        var api = RestClient.builder().baseUrl(url).defaultHeaders(h -> h.setBasicAuth("supervisor", clave)).build();
        var admin = RestClient.builder().baseUrl(url).defaultHeaders(h -> h.setBasicAuth("admin", claveAdmin)).build();
        return new CatalogoGateway() {
            public List<Buzo> buzos() {
                return consultar("/api/v1/buzos", Buzo[].class);
            }
            public List<Centro> centros() {
                return consultar("/api/v1/centros", Centro[].class);
            }
            public Buzo crearBuzo(Buzo ficha) {
                return escribir(admin.post().uri("/api/v1/buzos"), ficha);
            }
            public Buzo editarBuzo(Long id, Buzo ficha) {
                return escribir(admin.put().uri("/api/v1/buzos/{id}", id), ficha);
            }
            public void borrarBuzo(Long id) {
                try {
                    admin.delete().uri("/api/v1/buzos/{id}", id).retrieve().toBodilessEntity();
                }
                catch (RestClientResponseException e) {
                    int codigo = e.getStatusCode().value();
                    if (codigo == 400 || codigo == 404 || codigo == 409)throw new ResponseStatusException(e.getStatusCode(),
                        "El catálogo rechazó la eliminación");
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo confirmar la eliminación en catálogo");
                } catch (RestClientException e) {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo confirmar la eliminación en catálogo");
                }
            }
            private Buzo escribir(RestClient.RequestBodySpec solicitud, Buzo ficha) {
                try {
                    var guardado = solicitud.contentType(org.springframework.http.MediaType.APPLICATION_JSON).body(ficha).retrieve().body(Buzo.class);
                    if (guardado == null)throw new IllegalStateException("Respuesta vacía");
                    return guardado;
                } catch (RestClientResponseException e) {
                    int codigo = e.getStatusCode().value();
                    if (codigo == 400 || codigo == 404 || codigo == 409)throw new ResponseStatusException(e.getStatusCode(),
                        "El catálogo rechazó la ficha");
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo confirmar el guardado en catálogo");
                } catch (RestClientException | IllegalStateException e) {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo confirmar el guardado en catálogo");
                }
            }
            private <T> List<T> consultar(String path, Class<T[]> tipo) {
                try {
                    var respuesta = api.get().uri(path).retrieve().body(tipo);
                    if (respuesta == null)throw new IllegalStateException("Respuesta vacía");
                    return Arrays.asList(respuesta);
                } catch (RestClientException | IllegalStateException e) {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catálogo no disponible; no se puede validar la faena");
                }
            }
        };
    }
}
