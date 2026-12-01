package cl.aquacheck.api;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
@OpenAPIDefinition(info = @Info(title = "AquaCheck API", version = "1.0", description = "Gestión y registro de seguridad. No sustituye la autorización marítima ni profesional."),
    security = @SecurityRequirement(name = "basicAuth"))
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class SecurityConfig {
    @Bean UserDetailsService users(@Value("${aquacheck.supervisor.password}") String supervisor, @Value("${aquacheck.admin.password}") String admin,
        @Value("${aquacheck.jefe.password:}") String jefe) {
        if (supervisor.length()<8 || admin.length()<8 || supervisor.equals(admin)) throw new IllegalStateException("Configura SUPERVISOR_PASSWORD y ADMIN_PASSWORD distintos (mínimo 8 caracteres)");
        var encoder = new BCryptPasswordEncoder();
        var manager = new InMemoryUserDetailsManager(User.withUsername("supervisor").password(encoder.encode(supervisor)).roles("SUPERVISOR").build(),
            User.withUsername("admin").password(encoder.encode(admin)).roles("ADMIN").build());
        if (!jefe.isBlank()) {
            if (jefe.length()<8 || jefe.equals(admin) || jefe.equals(supervisor))throw new IllegalStateException("JEFE_PASSWORD debe ser distinta y de al menos 8 caracteres");
            manager.createUser(User.withUsername("jefe").password(encoder.encode(jefe)).roles("JEFE_CENTRO").build());
        }
        return manager;
    }
    @Bean BCryptPasswordEncoder encoder() {
        return new BCryptPasswordEncoder();
    }
    @Bean SecurityFilterChain security(HttpSecurity http, CuentaAuthProvider cuentas, UserDetailsService users,
        BCryptPasswordEncoder encoder) throws Exception {
        var bootstrap = new org.springframework.security.authentication.dao.DaoAuthenticationProvider(users);
        bootstrap.setPasswordEncoder(encoder);
        return http.authenticationProvider(cuentas).authenticationProvider(bootstrap).csrf(c -> c.disable()).sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(a -> a.requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
            .requestMatchers("/admin", "/admin/**", "/api/v1/panel/**", "/api/v1/usuarios", "/api/v1/usuarios/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.PUT, "/api/v1/alertas/**").hasRole("JEFE_CENTRO")
            .requestMatchers(HttpMethod.GET, "/api/v1/alertas/**").hasAnyRole("ADMIN", "JEFE_CENTRO",
                "SUPERVISOR")
            .requestMatchers(HttpMethod.POST, "/api/v1/puertos/**").hasAnyRole("ADMIN", "JEFE_CENTRO")
            .requestMatchers(HttpMethod.POST, "/api/v1/faenas/*/revision", "/api/v1/faenas/*/decision").hasRole("JEFE_CENTRO")
            .requestMatchers(HttpMethod.POST, "/api/v1/faenas/**").hasRole("SUPERVISOR")
            .requestMatchers(HttpMethod.PUT, "/api/v1/faenas/**").hasRole("SUPERVISOR")
            .requestMatchers(HttpMethod.POST, "/api/v1/buzos/**", "/api/v1/centros/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.PUT, "/api/v1/buzos/**", "/api/v1/centros/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.DELETE, "/api/v1/faenas/**").hasRole("SUPERVISOR")
            .requestMatchers(HttpMethod.DELETE, "/api/v1/**").hasRole("ADMIN")
            .anyRequest().hasAnyRole("SUPERVISOR", "ADMIN", "JEFE_CENTRO"))
        .httpBasic(org.springframework.security.config.Customizer.withDefaults()).build();
    }
}
