package ucsal.ms_instituicao.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class InstituicaoControllerTest {

    @Autowired
    private MockMvc mvc;

    private JwtRequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"));
    }

    private JwtRequestPostProcessor colaborador() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_COLABORADOR"));
    }

    @Test
    void dadosIniciaisCriamUcsalECentroAcademicoId1() throws Exception {
        mvc.perform(get("/api/ies/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sigla").value("UCSAL"));

        mvc.perform(get("/api/centros-academicos/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.iesId").value(1))
                .andExpect(jsonPath("$.status").value("ATIVO"));
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/api/ies")).andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioQueNaoEAdminRetorna403() throws Exception {
        mvc.perform(get("/api/centros-academicos").with(colaborador()))
                .andExpect(status().isForbidden());
    }

    @Test
    void criaCentroAcademico() throws Exception {
        mvc.perform(post("/api/centros-academicos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"CA Computacao\",\"coordenador\":\"Joao\",\"iesId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("CA Computacao"))
                .andExpect(jsonPath("$.coordenador").value("Joao"))
                .andExpect(jsonPath("$.status").value("ATIVO"));
    }

    @Test
    void centroAcademicoSemIesIdRetorna400() throws Exception {
        mvc.perform(post("/api/centros-academicos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"CA Sem IES\",\"coordenador\":\"Joao\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.iesId").exists());
    }

    @Test
    void iesSemNomeRetorna400() throws Exception {
        mvc.perform(post("/api/ies").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sigla\":\"X\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists());
    }

    @Test
    void centroAcademicoInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/centros-academicos/999").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Centro Academico nao encontrado: 999"));
    }

    @Test
    void inativarCentroAcademicoNaoApagaORegistro() throws Exception {
        mvc.perform(patch("/api/centros-academicos/1/inativar").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INATIVO"));

        mvc.perform(get("/api/centros-academicos/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INATIVO"));
    }

    @Test
    void inativarIes() throws Exception {
        mvc.perform(patch("/api/ies/1/inativar").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INATIVO"));
    }
}
