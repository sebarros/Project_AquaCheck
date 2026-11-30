package cl.aquacheck.api;
import java.util.*;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.*;
import org.springframework.security.core.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClientException;
import org.springframework.stereotype.Component;
@Component
class CuentaAuthProvider implements AuthenticationProvider {
    private final CuentaService cuentas;
    private final Environment env;
    CuentaAuthProvider(CuentaService cuentas, Environment env) {
        this.cuentas = cuentas;
        this.env = env;
    }
    @Override public Authentication authenticate(Authentication a) {
        String usuario = a.getName(), clave = Objects.toString(a.getCredentials(), "");
        if (CuentaService.RESERVADOS.contains(usuario))return null;
        CuentaService.Perfil p;
        if (env.matchesProfiles("operaciones")) {
            try {
                var r = RestClient.builder().baseUrl(env.getProperty("CATALOGO_URL", "http://localhost:8081")).defaultHeaders(h -> h.setBasicAuth(usuario,
                        clave)).build().get().uri("/api/v1/sesion").retrieve().body(Map.class);
                if (r == null)throw new BadCredentialsException("Sesión inválida");
                String rol = Objects.toString(r.get("rol"), "");
                String centro = Objects.toString(r.get("centroId"), "");
                p = new CuentaService.Perfil(usuario, Objects.toString(r.get("nombre"), ""), rol, centro.isBlank()?null:Long.valueOf(centro),
                    true);
            } catch (RestClientResponseException e) {
                if (e.getStatusCode().value() == 401 || e.getStatusCode().value() == 403)throw new BadCredentialsException("Credenciales inválidas");
                throw new AuthenticationServiceException("Catálogo no disponible");
            } catch (RestClientException e) {
                throw new AuthenticationServiceException("Catálogo no disponible");
            }
        } else p = cuentas.autenticar(usuario, clave);
        if (p == null || !Set.of("SUPERVISOR", "JEFE_CENTRO", "ADMIN").contains(p.rol()))throw new BadCredentialsException("Credenciales inválidas");
        return UsernamePasswordAuthenticationToken.authenticated(p, null, List.of(new SimpleGrantedAuthority("ROLE_" + p.rol())));
    }
    @Override public boolean supports(Class<?> c) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(c);
    }
}
