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
@OpenAPIDefinition(info=@Info(title="AquaCheck API",version="1.0",description="MVP académico; no autoriza buceo real"),security=@SecurityRequirement(name="basicAuth"))
@SecurityScheme(name="basicAuth",type=SecuritySchemeType.HTTP,scheme="basic")
public class SecurityConfig {
    @Bean UserDetailsService users(@Value("${aquacheck.supervisor.password}") String supervisor,@Value("${aquacheck.admin.password}") String admin) {
        if(supervisor.length()<8 || admin.length()<8 || supervisor.equals(admin)) throw new IllegalStateException("Configura SUPERVISOR_PASSWORD y ADMIN_PASSWORD distintos (mínimo 8 caracteres)");
        var encoder=new BCryptPasswordEncoder();
        return new InMemoryUserDetailsManager(User.withUsername("supervisor").password(encoder.encode(supervisor)).roles("SUPERVISOR").build(),User.withUsername("admin").password(encoder.encode(admin)).roles("ADMIN").build());
    }
    @Bean BCryptPasswordEncoder encoder(){return new BCryptPasswordEncoder();}
    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a->a.requestMatchers("/swagger-ui/**","/swagger-ui.html","/v3/api-docs/**").permitAll()
                .requestMatchers("/admin", "/admin/**", "/api/v1/panel/**").hasRole("ADMIN")
                .requestMatchers("/api/v1/alertas/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST,"/api/v1/buzos/**","/api/v1/centros/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT,"/api/v1/buzos/**","/api/v1/centros/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE,"/api/v1/**").hasRole("ADMIN")
                .anyRequest().hasAnyRole("SUPERVISOR","ADMIN"))
            .httpBasic(org.springframework.security.config.Customizer.withDefaults()).build();
    }
}
