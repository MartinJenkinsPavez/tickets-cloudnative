package cl.duoc.bff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * El BFF exige un token JWT valido de Azure AD y aplica los mismos roles que ms-tickets:
 *   - Tickets.Cliente   : ve eventos y compra entradas.
 *   - Tickets.Descargar : descarga comprobantes.
 *   - Tickets.Admin     : agrega eventos y opera las colas.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.roles.admin}")    private String rolAdmin;
    @Value("${app.roles.descarga}") private String rolDescarga;
    @Value("${app.roles.cliente}")  private String rolCliente;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/eventos", "/api/eventos/*").hasAnyRole(rolCliente, rolAdmin)
                .requestMatchers(HttpMethod.GET, "/api/compras/*/comprobante").hasAnyRole(rolCliente, rolDescarga, rolAdmin)
                .requestMatchers(HttpMethod.POST, "/api/compras").hasAnyRole(rolCliente, rolAdmin)
                .requestMatchers(HttpMethod.GET, "/api/compras", "/api/compras/*").hasAnyRole(rolCliente, rolAdmin)
                // Agregar/modificar eventos y operar las colas: solo Admin
                .anyRequest().hasRole(rolAdmin)
            )
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    /** Convierte el claim "roles" del token de Azure en autoridades ROLE_xxx de Spring. */
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }
}
