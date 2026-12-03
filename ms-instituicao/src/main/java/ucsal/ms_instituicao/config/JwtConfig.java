package ucsal.ms_instituicao.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Valida o token emitido pelo ms-seguranca (chave publica via JWKS + emissor)
 * e transforma o perfil do usuario em ROLE_<PERFIL> (ex.: ROLE_ADMINISTRADOR).
 */
@Configuration
public class JwtConfig {

    // Claims onde o perfil do usuario pode vir no token
    private static final List<String> CLAIMS_PERFIL = List.of("roles", "perfis", "perfil", "role");

    @Bean
    public JwtDecoder jwtDecoder(@Value("${app.jwt.jwk-set-uri}") String jwkSetUri,
                                 @Value("${app.jwt.emissor}") String emissor) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(emissor));
        return decoder;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(JwtConfig::extrairPerfis);
        return converter;
    }

    private static Collection<GrantedAuthority> extrairPerfis(Jwt jwt) {
        List<GrantedAuthority> autoridades = new ArrayList<>();
        for (String claim : CLAIMS_PERFIL) {
            Object valor = jwt.getClaims().get(claim);
            if (valor instanceof Collection<?> lista) {
                lista.forEach(p -> autoridades.add(paraRole(p.toString())));
            } else if (valor != null) {
                autoridades.add(paraRole(valor.toString()));
            }
        }
        return autoridades;
    }

    private static GrantedAuthority paraRole(String perfil) {
        return new SimpleGrantedAuthority(perfil.startsWith("ROLE_") ? perfil : "ROLE_" + perfil);
    }
}
