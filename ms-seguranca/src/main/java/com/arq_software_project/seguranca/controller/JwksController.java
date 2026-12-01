package com.arq_software_project.seguranca.controller;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// Publica só a chave PÚBLICA. Nos outros microsserviços basta configurar:
// spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://ms-seguranca:8082/.well-known/jwks.json
@RestController
public class JwksController {

    private final Map<String, Object> jwks;

    public JwksController(RSAKey chaveRsa) {
        this.jwks = new JWKSet(chaveRsa.toPublicJWK()).toJSONObject();
    }

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> jwks() {
        return jwks;
    }
}
