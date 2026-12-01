package com.arq_software_project.docente.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class SecurityConfig {

    private static final String ADMINISTRADOR = "ADMINISTRADOR";
    private static final String COLABORADOR = "COLABORADOR";

    // RNF005: origens do Front-End (Angular) autorizadas
    @Value("${app.cors.allowed-origins}")
    private List<String> origensPermitidas;

    @Value("${app.interno.chave}")
    private String chaveInterna;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new ChaveInternaFilter(chaveInterna), BearerTokenAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        // Chamadas de outros microsserviços (cabeçalho X-Internal-Key)
                        .requestMatchers("/internal/**").hasRole(ChaveInternaFilter.PERFIL_SERVICO)
                        // Resumo de vários docentes: qualquer usuário logado (telas de disponibilidade, mapa etc.)
                        .requestMatchers(HttpMethod.GET, "/api/docentes/lote").authenticated()
                        // RF013: o Mapa Final lista os docentes (somente leitura)
                        .requestMatchers(HttpMethod.GET, "/api/docentes", "/api/docentes/**")
                        .hasAnyRole(ADMINISTRADOR, COLABORADOR)
                        // Item 5: cadastro, edição e inativação de docentes
                        .requestMatchers("/api/docentes", "/api/docentes/**").hasRole(ADMINISTRADOR)
                        .anyRequest().authenticated())
                // Token ausente, inválido ou expirado -> 401
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)));
        return http.build();
    }

    // RNF005: CORS restrito às origens do Front-End
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origensPermitidas);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "OPTIONS"));
        config.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
        config.setExposedHeaders(List.of(HttpHeaders.LOCATION));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
