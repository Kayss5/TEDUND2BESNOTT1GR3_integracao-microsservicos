package com.arq_software_project.seguranca;

import com.arq_software_project.seguranca.repository.CredencialRepository;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Serviço inteiro (segurança real + H2): fluxo que o ms-docente e o front usam
@SpringBootTest
@AutoConfigureMockMvc
class SegurancaIntegracaoTest {

    private static final String CHAVE = "chave-interna-de-teste-123";
    private static final String NOVA_CREDENCIAL = """
            {"docenteId": 10, "matricula": "2026010", "email": "ana@ucsal.br", "nomeCompleto": "Ana Souza",
             "senha": "senha1234", "perfis": ["COLABORADOR", "USUARIO"]}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CredencialRepository repository;

    @BeforeEach
    void limpar() {
        repository.deleteAll();
    }

    @Test
    void rotaInternaSemChaveOuComChaveErradaResponde401() throws Exception {
        mockMvc.perform(post("/internal/credenciais").contentType(MediaType.APPLICATION_JSON).content(NOVA_CREDENCIAL))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/internal/credenciais").header("X-Internal-Key", "chave-errada-qualquer-1")
                        .contentType(MediaType.APPLICATION_JSON).content(NOVA_CREDENCIAL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void credencialCriadaGuardaSoOHashENaoDevolveASenha() throws Exception {
        criarCredencial()
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/internal/credenciais/10"))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist());

        String hash = repository.findById(10L).orElseThrow().getSenhaHash();
        assertFalse(hash.contains("senha1234"));
        assertEquals("$2a$", hash.substring(0, 4));

        // Mesma credencial de novo -> 409
        criarCredencial().andExpect(status().isConflict());
    }

    @Test
    void loginEmiteTokenRs256ValidavelPelaChavePublicaDoJwks() throws Exception {
        criarCredencial();

        String token = login("2026010", "senha1234");

        // É assim que os outros microsserviços validam o token: só com a chave pública do JWKS
        String jwks = mockMvc.perform(get("/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"))
                .andExpect(jsonPath("$.keys[0].d").doesNotExist())   // parte privada nunca sai
                .andReturn().getResponse().getContentAsString();
        RSAKey publica = (RSAKey) JWKSet.parse(jwks).getKeys().getFirst();
        Jwt jwt = NimbusJwtDecoder.withPublicKey(publica.toRSAPublicKey()).build().decode(token);

        assertEquals("tedund-ms-seguranca", jwt.getClaimAsString("iss"));
        assertEquals("ana@ucsal.br", jwt.getSubject());
        assertEquals(10L, ((Number) jwt.getClaim("id")).longValue());
        assertEquals("2026010", jwt.getClaimAsString("matricula"));
        assertEquals(List.of("COLABORADOR", "USUARIO"), jwt.getClaimAsStringList("perfis"));
        assertNotNull(jwt.getExpiresAt());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.nomeCompleto").value("Ana Souza"));
    }

    @Test
    void rotaProtegidaSemTokenOuComTokenAdulteradoResponde401() throws Exception {
        criarCredencial();
        String token = login("2026010", "senha1234");

        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void inativarBloqueiaLoginEReativarLibera() throws Exception {
        criarCredencial();

        alterarStatus(false);
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matricula\":\"2026010\",\"senha\":\"senha1234\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Usuário inativo"));

        alterarStatus(true);
        assertNotNull(login("2026010", "senha1234"));
    }

    @Test
    void atualizacaoSemSenhaMantemASenhaEComSenhaTroca() throws Exception {
        criarCredencial();

        mockMvc.perform(put("/internal/credenciais/10").header("X-Internal-Key", CHAVE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"matricula": "2026010", "email": "ana.souza@ucsal.br", "nomeCompleto": "Ana Souza",
                                 "perfis": ["ADMINISTRADOR"]}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana.souza@ucsal.br"))
                .andExpect(jsonPath("$.perfis[0]").value("ADMINISTRADOR"));
        assertNotNull(login("2026010", "senha1234"));

        mockMvc.perform(put("/internal/credenciais/10").header("X-Internal-Key", CHAVE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"matricula": "2026010", "email": "ana.souza@ucsal.br", "nomeCompleto": "Ana Souza",
                                 "senha": "outraSenha1", "perfis": ["ADMINISTRADOR"]}"""))
                .andExpect(status().isOk());
        assertNotNull(login("2026010", "outraSenha1"));
    }

    @Test
    void exclusaoEhIdempotente() throws Exception {
        criarCredencial();
        mockMvc.perform(delete("/internal/credenciais/10").header("X-Internal-Key", CHAVE))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/internal/credenciais/10").header("X-Internal-Key", CHAVE))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/internal/credenciais/10").header("X-Internal-Key", CHAVE))
                .andExpect(status().isNotFound());
    }

    private org.springframework.test.web.servlet.ResultActions criarCredencial() throws Exception {
        return mockMvc.perform(post("/internal/credenciais").header("X-Internal-Key", CHAVE)
                .contentType(MediaType.APPLICATION_JSON).content(NOVA_CREDENCIAL));
    }

    private void alterarStatus(boolean ativo) throws Exception {
        mockMvc.perform(patch("/internal/credenciais/10/status").header("X-Internal-Key", CHAVE)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ativo\": " + ativo + "}"))
                .andExpect(status().isOk());
    }

    private String login(String matricula, String senha) throws Exception {
        String corpo = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matricula\":\"" + matricula + "\",\"senha\":\"" + senha + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.token");
    }
}
