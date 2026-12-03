package ucsal.ms_curso.controller;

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
class CursoControllerTest {

    private static final String CURSO_JSON =
            "{\"nome\":\"ADS\",\"descricao\":\"Analise e Desenvolvimento\",\"cargaHoraria\":2400}";

    @Autowired
    private MockMvc mvc;

    private JwtRequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"));
    }

    private JwtRequestPostProcessor colaborador() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_COLABORADOR"));
    }

    private JwtRequestPostProcessor docente() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_DOCENTE"));
    }

    private void criarCurso() throws Exception {
        mvc.perform(post("/api/cursos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(CURSO_JSON))
                .andExpect(status().isCreated());
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/api/cursos")).andExpect(status().isUnauthorized());
    }

    @Test
    void qualquerUsuarioLogadoPodeLer() throws Exception {
        mvc.perform(get("/api/cursos").with(docente())).andExpect(status().isOk());
        mvc.perform(get("/api/disciplinas").with(docente())).andExpect(status().isOk());
    }

    @Test
    void adminCriaCurso() throws Exception {
        mvc.perform(post("/api/cursos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(CURSO_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("ADS"))
                .andExpect(jsonPath("$.status").value("ATIVO"));
    }

    @Test
    void colaboradorNaoPodeAlterarCurso() throws Exception {
        mvc.perform(post("/api/cursos").with(colaborador())
                        .contentType(MediaType.APPLICATION_JSON).content(CURSO_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void colaboradorPodeCriarDisciplina() throws Exception {
        criarCurso();
        mvc.perform(post("/api/disciplinas").with(colaborador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Java\",\"cargaHoraria\":80,\"cursoId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cursoId").value(1))
                .andExpect(jsonPath("$.cursoNome").value("ADS"))
                .andExpect(jsonPath("$.status").value("ATIVO"));
    }

    @Test
    void docenteNaoPodeAlterarDisciplina() throws Exception {
        criarCurso();
        mvc.perform(post("/api/disciplinas").with(docente())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Java\",\"cargaHoraria\":80,\"cursoId\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void cursoSemNomeRetorna400() throws Exception {
        mvc.perform(post("/api/cursos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"cargaHoraria\":100}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists());
    }

    @Test
    void disciplinaSemCursoIdRetorna400() throws Exception {
        mvc.perform(post("/api/disciplinas").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Java\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.cursoId").exists());
    }

    @Test
    void cursoInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/cursos/999").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Curso nao encontrado: 999"));
    }

    @Test
    void inativarCursoNaoApagaCursoNemDisciplinas() throws Exception {
        criarCurso();
        mvc.perform(post("/api/disciplinas").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Java\",\"cargaHoraria\":80,\"cursoId\":1}"))
                .andExpect(status().isCreated());

        mvc.perform(patch("/api/cursos/1/inativar").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INATIVO"));

        mvc.perform(get("/api/cursos/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INATIVO"));

        mvc.perform(get("/api/disciplinas/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVO"));
    }

    @Test
    void inativarDisciplina() throws Exception {
        criarCurso();
        mvc.perform(post("/api/disciplinas").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Java\",\"cargaHoraria\":80,\"cursoId\":1}"))
                .andExpect(status().isCreated());

        mvc.perform(patch("/api/disciplinas/1/inativar").with(colaborador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INATIVO"));
    }
}
