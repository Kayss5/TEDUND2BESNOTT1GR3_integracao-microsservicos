package com.arq_software_project.apigateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * O token (JWT RS256) é emitido pelo ms-seguranca, que publica a chave pública em
 * /.well-known/jwks.json. O gateway só valida: busca as chaves na primeira requisição
 * autenticada e as mantém em cache (sobe mesmo se o ms-seguranca ainda não estiver no ar).
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String ADMINISTRADOR = "ADMINISTRADOR";
    private static final String COLABORADOR = "COLABORADOR";
    private static final String USUARIO = "USUARIO";

    @Bean
    ReactiveJwtDecoder jwtDecoder(@Value("${app.jwt.jwk-set-uri}") String jwkSetUri,
                                  @Value("${app.jwt.emissor}") String emissor) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri)
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();
        // Valida expiração e emissor (só aceita tokens do ms-seguranca).
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(emissor));
        return decoder;
    }

    /** Claim "perfis" -> ROLE_ADMINISTRADOR, ROLE_COLABORADOR, ROLE_USUARIO. */
    @Bean
    ReactiveJwtAuthenticationConverterAdapter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("perfis");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }

    /** RNF005: o front Angular chama o gateway direto do navegador, então o CORS é resolvido aqui. */
    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins}") List<String> origensPermitidas) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origensPermitidas);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setExposedHeaders(List.of("Location"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    @Bean
    SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http,
                                                     ReactiveJwtDecoder jwtDecoder,
                                                     ReactiveJwtAuthenticationConverterAdapter converter,
                                                     CorsConfigurationSource corsConfigurationSource) {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                // Mesmas regras de acesso do monólito (SecurityConfig do TEDUND1BESNOTT1GR3_BACK), aplicadas
                // na entrada única. A ordem importa: vale a primeira regra que casar com a requisição.
                .authorizeExchange(ex -> ex
                        .pathMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        // Leitura de cursos e disciplinas: qualquer usuário logado
                        .pathMatchers(HttpMethod.GET, "/api/cursos/**", "/api/disciplinas/**").authenticated()
                        // RF016: o usuário precisa ver a grade do colaborador para lançar a disponibilidade
                        .pathMatchers(HttpMethod.GET, "/api/horarios-colaborador/**").authenticated()
                        // Item 7: o colaborador cadastra, edita e inativa disciplinas
                        .pathMatchers("/api/disciplinas/**").hasAnyRole(ADMINISTRADOR, COLABORADOR)
                        // RF010 / RF011: o colaborador mantém a grade de dias e horários
                        .pathMatchers("/api/horarios-colaborador/**").hasAnyRole(ADMINISTRADOR, COLABORADOR)
                        // RF013: o Mapa Final lista as disponibilidades e os docentes (somente leitura)
                        .pathMatchers(HttpMethod.GET, "/api/horarios-usuario").hasAnyRole(ADMINISTRADOR, COLABORADOR)
                        // Resumo de docentes por id: qualquer usuário logado (como no ms-docente)
                        .pathMatchers(HttpMethod.GET, "/api/docentes/lote").authenticated()
                        .pathMatchers(HttpMethod.GET, "/api/docentes", "/api/docentes/**").hasAnyRole(ADMINISTRADOR, COLABORADOR)
                        // RF016 / RF017: o usuário lança a própria disponibilidade e os interesses
                        .pathMatchers("/api/horarios-usuario/**").hasRole(USUARIO)
                        .pathMatchers("/api/interesses-disciplinas/**").hasRole(USUARIO)
                        // Item 9: relatórios do colaborador
                        .pathMatchers("/api/relatorios/colaborador/**").hasAnyRole(ADMINISTRADOR, COLABORADOR)
                        // Itens 2 a 5: cadastros, relatórios do administrador, histórico de relatórios e auditoria (RF007)
                        .pathMatchers("/api/ies/**", "/api/centros-academicos/**", "/api/cursos/**", "/api/docentes/**",
                                "/api/relatorios/administrador/**", "/api/relatorios/emitidos/**",
                                "/api/auditoria/**").hasRole(ADMINISTRADOR)
                        // Item 8: Mapa Final
                        .pathMatchers("/api/mapa-final/**").hasAnyRole(ADMINISTRADOR, COLABORADOR)
                        // Qualquer outra rota (ex.: /api/auth/me, /api/relatorios/usuario): basta estar logado
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt
                                .jwtDecoder(jwtDecoder)
                                .jwtAuthenticationConverter(converter)));
        return http.build();
    }
}
