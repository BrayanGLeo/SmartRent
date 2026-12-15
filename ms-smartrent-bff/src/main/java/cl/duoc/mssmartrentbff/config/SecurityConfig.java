package cl.duoc.mssmartrentbff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.config.Customizer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    private static final String ROLE_PREFIX = "ROLE_";
    private static final String ROLE_ADMIN = "ROLE_ADMIN";
    private static final String ADMIN_ROLE_NAME = "Administrador";
    private static final String ROLE_AUDITOR = "ROLE_AUDITOR";
    private static final String AUDITOR_ROLE_NAME = "Auditor";
    private static final String ROLE_JEFEBODEGA = "ROLE_JEFEBODEGA";
    private static final String JEFEBODEGA_ROLE_NAME = "JefeBodega";
    private static final String ROLE_ARRENDATARIO = "ROLE_ARRENDATARIO";
    private static final String ARRENDATARIO_ROLE_NAME = "Arrendatario";
    private static final Set<String> INTERNAL_ROLES = Set.of(
            ROLE_ADMIN, ADMIN_ROLE_NAME, ROLE_JEFEBODEGA, JEFEBODEGA_ROLE_NAME, ROLE_AUDITOR, AUDITOR_ROLE_NAME
    );
    private static final String EXPECTED_CLIENT_ID = "749dc676-d557-460a-b138-dac9a6744b6e";
    private static final String EXPECTED_APP_ID_URI = "api://749dc676-d557-460a-b138-dac9a6744b6e";

    @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri:https://753ae9df-d5ec-4c6b-8227-b334fc775087.ciamlogin.com/753ae9df-d5ec-4c6b-8227-b334fc775087/discovery/v2.0/keys}")
    private String jwkSetUri;

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:https://753ae9df-d5ec-4c6b-8227-b334fc775087.ciamlogin.com/753ae9df-d5ec-4c6b-8227-b334fc775087/v2.0}")
    private String issuerUri;

    @Value("${smartrent.cors.allowed-origins:http://localhost:4200,http://127.0.0.1:4200,http://localhost,https://tv9aux1za4.execute-api.us-east-1.amazonaws.com}")
    private String allowedOriginsProp = "http://localhost:4200,http://127.0.0.1:4200,http://localhost,https://tv9aux1za4.execute-api.us-east-1.amazonaws.com";

    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();

        OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(issuerUri);
        OAuth2TokenValidator<Jwt> audienceValidator = new JwtClaimValidator<>(
                "aud",
                aud -> {
                    if (aud instanceof java.util.Collection<?> col) {
                        return col.contains(EXPECTED_CLIENT_ID) || col.contains(EXPECTED_APP_ID_URI);
                    }
                    if (aud instanceof String str) {
                        return EXPECTED_CLIENT_ID.equals(str) || EXPECTED_APP_ID_URI.equals(str);
                    }
                    return false;
                }
        );

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(withIssuer, audienceValidator));
        return decoder;
    }

    @SuppressWarnings("java:S4502")
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtDecoder jwtDecoder, JwtAuthenticationConverter conv) throws Exception {
        http.csrf(csrf -> csrf.disable());
        http.cors(Customizer.withDefaults());
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/actuator/health"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/actuator/health/**"))
                .permitAll()
                .requestMatchers(
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher(HttpMethod.GET, "/api/catalog/services/all/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher(HttpMethod.GET, "/v1/api/catalog/services/all/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher(HttpMethod.GET, "/v2/api/catalog/services/all/**"))
                .hasAnyAuthority(ROLE_ADMIN, ADMIN_ROLE_NAME, ROLE_JEFEBODEGA, JEFEBODEGA_ROLE_NAME)
                .requestMatchers(
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher(HttpMethod.GET, "/api/catalog/services/*"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher(HttpMethod.GET, "/v1/api/catalog/services/*"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher(HttpMethod.GET, "/v2/api/catalog/services/*"))
                .permitAll()
                .requestMatchers(
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher(HttpMethod.GET, "/api/catalog/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher(HttpMethod.GET, "/v1/api/catalog/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher(HttpMethod.GET, "/v2/api/catalog/**"))
                .access((authentication, context) -> {
                    var authObj = authentication.get();
                    if (authObj == null || !authObj.isAuthenticated()) {
                        return new org.springframework.security.authorization.AuthorizationDecision(true);
                    }
                    boolean isInternalRole = authObj.getAuthorities().stream()
                            .anyMatch(ga -> {
                                String authority = ga.getAuthority();
                                return authority != null && INTERNAL_ROLES.contains(authority);
                            });
                    return new org.springframework.security.authorization.AuthorizationDecision(!isInternalRole);
                })
                .requestMatchers(
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/api/catalog/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v1/api/catalog/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v2/api/catalog/**"))
                .hasAnyAuthority(ROLE_ADMIN, ADMIN_ROLE_NAME, ROLE_JEFEBODEGA, JEFEBODEGA_ROLE_NAME)
                .requestMatchers(
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/api/users/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v1/api/users/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v2/api/users/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/users/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/api/admin/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/api/queues/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v1/api/queues/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v2/api/queues/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/api/exchanges/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v1/api/exchanges/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v2/api/exchanges/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/api/bindings/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v1/api/bindings/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v2/api/bindings/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/api/kafka/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v1/api/kafka/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v2/api/kafka/**"))
                .hasAnyAuthority(ROLE_ADMIN, ADMIN_ROLE_NAME)
                .requestMatchers(
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/reports/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/api/reports/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v1/api/reports/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v2/api/reports/**"))
                .hasAnyAuthority(ROLE_ADMIN, ADMIN_ROLE_NAME)
                .requestMatchers(
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/audit/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/api/audit/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v1/api/audit/**"),
                        org.springframework.security.web.util.matcher.AntPathRequestMatcher
                                .antMatcher("/v2/api/audit/**"))
                .hasAnyAuthority(ROLE_AUDITOR, AUDITOR_ROLE_NAME, ROLE_ADMIN, ADMIN_ROLE_NAME)
                .anyRequest().authenticated());
        http.oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.decoder(jwtDecoder).jwtAuthenticationConverter(conv)));
        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter scopes = new JwtGrantedAuthoritiesConverter();
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            // LinkedHashSet evita autoridades duplicadas manteniendo el orden
            var scopeAuthorities = scopes.convert(jwt);
            Set<GrantedAuthority> autoridades = new LinkedHashSet<>(
                    scopeAuthorities != null ? scopeAuthorities : List.of()
            );
            List<String> roles = jwt.getClaimAsStringList("roles");

            if (roles != null) {
                roles.forEach(r -> autoridades.addAll(mapRole(r)));
            }
            return new ArrayList<>(autoridades);
        });

        return converter;
    }

    /**
     * Normaliza un rol de Microsoft Entra ID a las autoridades que usan las reglas de seguridad.
     * Acepta variantes como "ADMIN", "Admin", "Administrador" o "ROLE_ADMIN" y siempre
     * produce el formato con prefijo ROLE_ (ej. ROLE_ADMIN, ROLE_JEFEBODEGA).
     */
    static List<GrantedAuthority> mapRole(String rawRole) {
        List<GrantedAuthority> result = new ArrayList<>();
        if (rawRole == null || rawRole.isBlank()) {
            return result;
        }
        String role = rawRole.trim();
        result.add(new SimpleGrantedAuthority(role));

        String normalized = role.toUpperCase(Locale.ROOT);
        if (normalized.startsWith(ROLE_PREFIX)) {
            normalized = normalized.substring(ROLE_PREFIX.length());
        }

        switch (normalized) {
            case "ADMIN", "ADMINISTRADOR" -> {
                result.add(new SimpleGrantedAuthority(ROLE_ADMIN));
                result.add(new SimpleGrantedAuthority(ADMIN_ROLE_NAME));
            }
            case "JEFEBODEGA", "JEFE_BODEGA", "JEFE BODEGA", "OPERADOR", "BODEGA" -> {
                result.add(new SimpleGrantedAuthority(ROLE_JEFEBODEGA));
                result.add(new SimpleGrantedAuthority(JEFEBODEGA_ROLE_NAME));
            }
            case "AUDITOR" -> {
                result.add(new SimpleGrantedAuthority(ROLE_AUDITOR));
                result.add(new SimpleGrantedAuthority(AUDITOR_ROLE_NAME));
            }
            case "ARRENDATARIO", "CLIENTE" -> {
                result.add(new SimpleGrantedAuthority(ROLE_ARRENDATARIO));
                result.add(new SimpleGrantedAuthority(ARRENDATARIO_ROLE_NAME));
            }
            default -> result.add(new SimpleGrantedAuthority(ROLE_PREFIX + normalized));
        }
        return result;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        List<String> origins = java.util.Arrays.stream(allowedOriginsProp.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Origin", "X-Requested-With"));
        config.setExposedHeaders(List.of("Authorization", "Content-Type", "WWW-Authenticate"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
