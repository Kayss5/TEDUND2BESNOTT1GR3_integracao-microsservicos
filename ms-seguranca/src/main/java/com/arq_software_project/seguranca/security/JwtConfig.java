package com.arq_software_project.seguranca.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

// JWT assinado com RS256: só este serviço tem a chave privada.
// Os outros microsserviços validam o token com a chave pública publicada em /.well-known/jwks.json.
@Configuration
public class JwtConfig {

    private final RSAKey chave;
    private final String emissor;

    public JwtConfig(@Value("${app.jwt.arquivo-chave:}") String arquivoChave,
                     @Value("${app.jwt.emissor}") String emissor) {
        this.chave = ChaveRsa.carregarOuGerar(arquivoChave);
        this.emissor = emissor;
    }

    @Bean
    public RSAKey chaveRsa() {
        return chave;
    }

    @Bean
    public JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(chave)));
    }

    // Este serviço também valida os próprios tokens (/api/auth/me e troca de senha)
    @Bean
    public JwtDecoder jwtDecoder() throws JOSEException {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(chave.toRSAPublicKey()).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(emissor));
        return decoder;
    }

    // Claim "perfis" -> ROLE_ADMINISTRADOR, ROLE_COLABORADOR, ROLE_USUARIO
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter perfis = new JwtGrantedAuthoritiesConverter();
        perfis.setAuthoritiesClaimName(TokenService.CLAIM_PERFIS);
        perfis.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(perfis);
        return converter;
    }
}
