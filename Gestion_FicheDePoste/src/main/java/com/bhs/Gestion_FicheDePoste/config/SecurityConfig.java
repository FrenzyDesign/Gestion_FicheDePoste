package com.bhs.Gestion_FicheDePoste.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.bhs.Gestion_FicheDePoste.security.JwtAuthentificationFilter;

@Configuration
@EnableMethodSecurity // Permet d'utiliser @PreAuthorize("hasAuthority('...')") dans les controllers
public class SecurityConfig {

    private final JwtAuthentificationFilter jwtFilter;   // Filtre JWT pour sécuriser les requêtes
    private final List<String> allowedOrigins;           // Origines autorisées (propriété app.cors.allowed-origins)

    public SecurityConfig(JwtAuthentificationFilter jwtFilter,
                          @Value("${app.cors.allowed-origins}") List<String> allowedOrigins) {
        this.jwtFilter = jwtFilter;
        this.allowedOrigins = allowedOrigins;
    }

    // ==========================
    // AuthenticationManager
    // ==========================
    @Bean
    public AuthenticationManager authenticationManager(HttpSecurity http) throws Exception {
        // Spring va utiliser automatiquement le UserDetailsService et le PasswordEncoder
        return http.getSharedObject(AuthenticationManager.class);
    }

    // ==========================
    // SecurityFilterChain
    // ==========================
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http.cors(cors -> cors.configurationSource(corsConfigurationSource()));
        http
            // Désactiver CSRF pour API stateless (JWT)
            .csrf(csrf -> csrf.disable())

            // Définir les accès aux endpoints
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/utilisateurs/authenticate").permitAll()       // login
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll() // Swagger (désactivé en prod)
                .requestMatchers("/api/utilisateurs/me", "/api/utilisateurs/access-matrix").authenticated()
                .requestMatchers("/api/utilisateurs/**").hasAuthority("MANAGE_USERS")
                .anyRequest().authenticated()                                        // tout le reste nécessite authentification
            )

            // Token absent ou expiré -> 401 (et non 403), pour que le frontend se déconnecte proprement
            .exceptionHandling(ex -> ex.authenticationEntryPoint(
                new org.springframework.security.web.authentication.HttpStatusEntryPoint(
                    org.springframework.http.HttpStatus.UNAUTHORIZED)))

            // Ajouter le filtre JWT avant le filtre standard UsernamePasswordAuthenticationFilter
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // CorsConfiguration pour autoriser le frontend à communiquer avec le backend
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
