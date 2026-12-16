package cl.duoc.tickets.config;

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
 * Todos los endpoints exigen un token JWT valido emitido por Azure AD.
 * Ademas se controlan 3 roles de aplicacion (claim "roles" del token):
 *   - Tickets.Cliente   : (EFT) ve los eventos y compra entradas.
 *   - Tickets.Descargar : solo puede usar los endpoints de descarga de tickets.
 *   - Tickets.Admin     : agrega eventos y puede usar el resto de los endpoints.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.roles.admin}")
    private String rolAdmin;

    @Value("${app.roles.descarga}")
    private String rolDescarga;

    @Value("${app.roles.cliente}")
    private String rolCliente;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/error").permitAll()
                // EFT: el cliente y el admin pueden ver los eventos; solo el admin los agrega o modifica
                .requestMatchers(HttpMethod.GET, "/eventos", "/eventos/*").hasAnyRole(rolCliente, rolAdmin)
                // EFT: comprobante de compra (descarga desde S3)
                .requestMatchers(HttpMethod.GET, "/compras/*/comprobante").hasAnyRole(rolCliente, rolDescarga, rolAdmin)
                // EFT: comprar entradas y ver el resumen de las compras
                .requestMatchers(HttpMethod.POST, "/compras").hasAnyRole(rolCliente, rolAdmin)
                .requestMatchers(HttpMethod.GET, "/compras", "/compras/*").hasAnyRole(rolCliente, rolAdmin)
                // Rol 1: solo descargar tickets
                .requestMatchers(HttpMethod.GET, "/tickets/descargar", "/tickets/*/descargar").hasRole(rolDescarga)
                // Rol 2: todo el resto de endpoints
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
