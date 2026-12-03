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

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class InstituicaoControllerTest {

    private static final String IES_JSON = """
            {"sigla":"  ufba ","nome":"Universidade Federal da Bahia","emailCentral":"contato@ufba.br",
             "telefoneCentral":"71 3283-0000","nomeReitor":"Paulo Miguez","proReitorias":"PROGRAD\\nPROPG"}
            """;

    private static final String CA_JSON = """
            {"nome":"CA Computacao","emailCentral":"ca@ucsal.br","telefoneCentral":"71 9999-0000",
             "coordenador":"Joao","iesId":1}
            """;

    @Autowired
    private MockMvc mvc;

    private JwtRequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"));
    }

    private JwtRequestPostProcessor colaborador() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_COLABORADOR"));
    }

    // ---------- seguranca ----------

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/api/ies")).andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioQueNaoEAdminRetorna403() throws Exception {
        mvc.perform(get("/api/centros-academicos").with(colaborador()))
                .andExpect(status().isForbidden());
    }

    // ---------- dados iniciais ----------

    @Test
    void dadosIniciaisCriamUcsalECentroAcademicoId1() throws Exception {
        mvc.perform(get("/api/ies/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sigla").value("UCSAL"))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.dataCadastro").exists());

        mvc.perform(get("/api/centros-academicos/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.iesId").value(1))
                .andExpect(jsonPath("$.status").value("ATIVO"));
    }

    // ---------- IES ----------

    @Test
    void criaIesComCamposDoMonolitoESiglaNormalizada() throws Exception {
        mvc.perform(post("/api/ies").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(IES_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.sigla").value("UFBA"))
                .andExpect(jsonPath("$.nome").value("Universidade Federal da Bahia"))
                .andExpect(jsonPath("$.emailCentral").value("contato@ufba.br"))
                .andExpect(jsonPath("$.telefoneCentral").value("71 3283-0000"))
                .andExpect(jsonPath("$.nomeReitor").value("Paulo Miguez"))
                .andExpect(jsonPath("$.proReitorias").value("PROGRAD\nPROPG"))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.dataCadastro").exists())
                .andExpect(jsonPath("$.dataCadastramento").doesNotExist())
                .andExpect(jsonPath("$.cnpj").doesNotExist());

        mvc.perform(get("/api/ies").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].sigla").value("UFBA"))
                .andExpect(jsonPath("$[1].nomeReitor").value("Paulo Miguez"))
                .andExpect(jsonPath("$[1].dataCadastro").exists());
    }

    @Test
    void siglaDeIesDuplicadaRetorna409() throws Exception {
        mvc.perform(post("/api/ies").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(IES_JSON))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/ies").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(IES_JSON.replace("  ufba ", "UFBA")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Regra de negócio violada"))
                .andExpect(jsonPath("$.detail").value("Já existe uma IES cadastrada com a sigla UFBA"));

        // Atualizar a UCSAL para a sigla da UFBA tambem e conflito
        mvc.perform(put("/api/ies/1").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(IES_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void atualizaIesMantendoAPropriaSigla() throws Exception {
        mvc.perform(put("/api/ies/1").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(IES_JSON.replace("  ufba ", "ucsal")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sigla").value("UCSAL"))
                .andExpect(jsonPath("$.nomeReitor").value("Paulo Miguez"));
    }

    @Test
    void iesInvalidaRetorna400ComMapaDeErros() throws Exception {
        mvc.perform(post("/api/ies").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sigla\":\"X\",\"emailCentral\":\"nao-e-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Erro de validação"))
                .andExpect(jsonPath("$.detail").value("Dados inválidos"))
                .andExpect(jsonPath("$.erros.nome").value("O nome não pode estar em branco"))
                .andExpect(jsonPath("$.erros.emailCentral").exists())
                .andExpect(jsonPath("$.erros.telefoneCentral").exists())
                .andExpect(jsonPath("$.erros.nomeReitor").exists())
                .andExpect(jsonPath("$.erros.sigla").doesNotExist());
    }

    @Test
    void iesInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/ies/999").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.detail").value("IES não encontrada: 999"));

        mvc.perform(patch("/api/ies/999/inativar").with(admin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void inativarEAtivarIesRetornam204() throws Exception {
        mvc.perform(patch("/api/ies/1/inativar").with(admin()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/ies/1").with(admin()))
                .andExpect(jsonPath("$.status").value("INATIVO"));

        mvc.perform(patch("/api/ies/1/ativar").with(admin()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/ies/1").with(admin()))
                .andExpect(jsonPath("$.status").value("ATIVO"));
    }

    @Test
    void naoExisteDeleteDeIes() throws Exception {
        mvc.perform(delete("/api/ies/1").with(admin()))
                .andExpect(status().isMethodNotAllowed());
    }

    // ---------- Centro Academico ----------

    @Test
    void criaCentroAcademicoComCamposDoMonolito() throws Exception {
        mvc.perform(post("/api/centros-academicos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(CA_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/centros-academicos/2")))
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.nome").value("CA Computacao"))
                .andExpect(jsonPath("$.emailCentral").value("ca@ucsal.br"))
                .andExpect(jsonPath("$.telefoneCentral").value("71 9999-0000"))
                .andExpect(jsonPath("$.coordenador").value("Joao"))
                .andExpect(jsonPath("$.iesId").value(1))
                .andExpect(jsonPath("$.iesNome").value("Universidade Catolica do Salvador"))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.dataCadastramento").exists());

        mvc.perform(get("/api/centros-academicos").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].iesNome").value("Universidade Catolica do Salvador"))
                .andExpect(jsonPath("$[1].dataCadastramento").exists());

        mvc.perform(get("/api/ies/1/centros-academicos").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].coordenador").value("Joao"));
    }

    @Test
    void listaCentrosFiltrandoPorStatus() throws Exception {
        mvc.perform(post("/api/centros-academicos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(CA_JSON))
                .andExpect(status().isCreated());
        mvc.perform(patch("/api/centros-academicos/1/inativar").with(admin()))
                .andExpect(status().isOk());

        mvc.perform(get("/api/centros-academicos").param("status", "ATIVO").with(admin()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(2));
        mvc.perform(get("/api/centros-academicos").param("status", "INATIVO").with(admin()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(1));
        mvc.perform(get("/api/centros-academicos").param("status", "XYZ").with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.status").exists());
    }

    @Test
    void centroAcademicoSemIesIdRetorna400() throws Exception {
        mvc.perform(post("/api/centros-academicos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"CA Sem IES\",\"coordenador\":\"Joao\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.iesId").value("A IES é obrigatória"));
    }

    @Test
    void centroAcademicoComIesInexistenteRetorna404() throws Exception {
        mvc.perform(post("/api/centros-academicos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(CA_JSON.replace("\"iesId\":1", "\"iesId\":99")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("IES não encontrada: 99"));
    }

    @Test
    void centroAcademicoInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/centros-academicos/999").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.detail").value("Centro Acadêmico não encontrado: 999"));
    }

    @Test
    void editaCentroAcademico() throws Exception {
        mvc.perform(put("/api/centros-academicos/1").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(CA_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("CA Computacao"));
    }

    @Test
    void inativarCentroAcademicoRetornaOCorpoENaoApaga() throws Exception {
        mvc.perform(patch("/api/centros-academicos/1/inativar").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("INATIVO"));

        mvc.perform(get("/api/centros-academicos/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INATIVO"));
    }
}
