package ucsal.ms_curso.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import ucsal.ms_curso.model.entity.Curso;
import ucsal.ms_curso.model.repository.CursoRepository;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CursoControllerTest {

    // O CA 42 nao existe em lugar nenhum: este servico nao valida nem chama o ms-instituicao,
    // apenas guarda o id e o nome que o API gateway enviou.
    private static final String CURSO_JSON = """
            {"sigla":" ADS ","descricao":"Analise e Desenvolvimento de Sistemas",
             "turnos":["NOTURNO","MATUTINO","NOTURNO"],"coordenador":"Maria",
             "centroAcademicoId":42,"centroAcademicoNome":"CA Computacao"}
            """;

    private static final String DISCIPLINA_JSON = """
            {"sigla":"JAVA1","descricao":"Programacao Java","cargaHoraria":80,"cursoId":1}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CursoRepository cursoRepository;

    @Autowired
    private JdbcTemplate jdbc;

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

    private void criarDisciplina() throws Exception {
        mvc.perform(post("/api/disciplinas").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(DISCIPLINA_JSON))
                .andExpect(status().isCreated());
    }

    // ---------- seguranca ----------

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
    void colaboradorNaoPodeAlterarCurso() throws Exception {
        mvc.perform(post("/api/cursos").with(colaborador())
                        .contentType(MediaType.APPLICATION_JSON).content(CURSO_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void docenteNaoPodeAlterarDisciplina() throws Exception {
        criarCurso();
        mvc.perform(post("/api/disciplinas").with(docente())
                        .contentType(MediaType.APPLICATION_JSON).content(DISCIPLINA_JSON))
                .andExpect(status().isForbidden());
    }

    // ---------- Curso ----------

    @Test
    void adminCriaCursoComCamposDoMonolito() throws Exception {
        mvc.perform(post("/api/cursos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(CURSO_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/cursos/1")))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sigla").value("ADS"))
                .andExpect(jsonPath("$.descricao").value("Analise e Desenvolvimento de Sistemas"))
                .andExpect(jsonPath("$.turnos", contains("MATUTINO", "NOTURNO")))
                .andExpect(jsonPath("$.coordenador").value("Maria"))
                .andExpect(jsonPath("$.centroAcademicoId").value(42))
                .andExpect(jsonPath("$.centroAcademicoNome").value("CA Computacao"))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.dataCadastramento").exists())
                .andExpect(jsonPath("$.nome").doesNotExist())
                .andExpect(jsonPath("$.disciplinas").doesNotExist());

        mvc.perform(get("/api/cursos").with(docente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sigla").value("ADS"))
                .andExpect(jsonPath("$[0].turnos", contains("MATUTINO", "NOTURNO")))
                .andExpect(jsonPath("$[0].centroAcademicoId").value(42))
                .andExpect(jsonPath("$[0].centroAcademicoNome").value("CA Computacao"))
                .andExpect(jsonPath("$[0].dataCadastramento").exists());
    }

    @Test
    void cursoGuardaIdENomeDoCentroAcademicoSemChamarOutroServico() throws Exception {
        criarCurso();

        Curso salvo = cursoRepository.findById(1L).orElseThrow();
        assertEquals(42L, salvo.getCentroAcademicoId());
        assertEquals("CA Computacao", salvo.getCentroAcademicoNome());
        assertEquals("MATUTINO,NOTURNO", salvo.getTurnos());

        // centroAcademicoNome e opcional: sem ele o curso e salvo com o nome nulo
        mvc.perform(post("/api/cursos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CURSO_JSON.replace(",\"centroAcademicoNome\":\"CA Computacao\"", "")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.centroAcademicoId").value(42))
                .andExpect(jsonPath("$.centroAcademicoNome").doesNotExist());
        assertNull(cursoRepository.findById(2L).orElseThrow().getCentroAcademicoNome());
    }

    @Test
    void turnoDesconhecidoNoBancoEIgnoradoNaLeitura() throws Exception {
        criarCurso();
        jdbc.update("update curso set turnos = 'VESPERTINO,INTEGRAL' where id = 1");

        mvc.perform(get("/api/cursos/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.turnos", contains("VESPERTINO")));
    }

    @Test
    void cursoInvalidoRetorna400ComMapaDeErros() throws Exception {
        mvc.perform(post("/api/cursos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"sigla\":\"ADS\",\"turnos\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Erro de validação"))
                .andExpect(jsonPath("$.detail").value("Dados inválidos"))
                .andExpect(jsonPath("$.erros.descricao").value("A descrição é obrigatória"))
                .andExpect(jsonPath("$.erros.turnos").value("Os turnos oferecidos são obrigatórios"))
                .andExpect(jsonPath("$.erros.coordenador").exists())
                .andExpect(jsonPath("$.erros.centroAcademicoId").value("O Centro Acadêmico é obrigatório"))
                .andExpect(jsonPath("$.erros.sigla").doesNotExist());
    }

    @Test
    void turnoForaDoEnumRetorna400() throws Exception {
        mvc.perform(post("/api/cursos").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CURSO_JSON.replace("\"MATUTINO\"", "\"INTEGRAL\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Erro de validação"));
    }

    @Test
    void cursoInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/cursos/999").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.detail").value("Curso não encontrado: 999"));

        mvc.perform(get("/api/cursos/999/disciplinas").with(admin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void editaCurso() throws Exception {
        criarCurso();
        mvc.perform(put("/api/cursos/1").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CURSO_JSON.replace("42", "7").replace("CA Computacao", "CA Saude")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.centroAcademicoId").value(7))
                .andExpect(jsonPath("$.centroAcademicoNome").value("CA Saude"));
    }

    @Test
    void inativarCursoRetornaOCorpoENaoApagaCursoNemDisciplinas() throws Exception {
        criarCurso();
        criarDisciplina();

        mvc.perform(patch("/api/cursos/1/inativar").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("INATIVO"));

        mvc.perform(get("/api/cursos/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INATIVO"));

        mvc.perform(get("/api/disciplinas/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVO"));

        mvc.perform(get("/api/cursos").param("status", "INATIVO").with(admin()))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/cursos").param("status", "ATIVO").with(admin()))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void naoExisteDeleteDeCurso() throws Exception {
        criarCurso();
        mvc.perform(delete("/api/cursos/1").with(admin()))
                .andExpect(status().isMethodNotAllowed());
    }

    // ---------- Disciplina ----------

    @Test
    void colaboradorCriaDisciplinaComCamposDoMonolito() throws Exception {
        criarCurso();
        mvc.perform(post("/api/disciplinas").with(colaborador())
                        .contentType(MediaType.APPLICATION_JSON).content(DISCIPLINA_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/disciplinas/1")))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sigla").value("JAVA1"))
                .andExpect(jsonPath("$.descricao").value("Programacao Java"))
                .andExpect(jsonPath("$.cargaHoraria").value(80))
                .andExpect(jsonPath("$.cursoId").value(1))
                .andExpect(jsonPath("$.cursoSigla").value("ADS"))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.dataCadastramento").exists());

        mvc.perform(get("/api/disciplinas").with(docente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].cursoSigla").value("ADS"));

        mvc.perform(get("/api/cursos/1/disciplinas").with(docente()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sigla").value("JAVA1"));
    }

    @Test
    void disciplinaInvalidaRetorna400() throws Exception {
        mvc.perform(post("/api/disciplinas").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sigla\":\"JAVA1\",\"descricao\":\"Java\",\"cargaHoraria\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.cargaHoraria").value("A carga horária deve ser maior que zero"))
                .andExpect(jsonPath("$.erros.cursoId").value("O Curso é obrigatório"));
    }

    @Test
    void disciplinaComCursoInexistenteRetorna404() throws Exception {
        mvc.perform(post("/api/disciplinas").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(DISCIPLINA_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Curso não encontrado: 1"));
    }

    @Test
    void disciplinaInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/disciplinas/999").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Disciplina não encontrada: 999"));
    }

    @Test
    void inativarDisciplinaRetornaOCorpo() throws Exception {
        criarCurso();
        criarDisciplina();

        mvc.perform(patch("/api/disciplinas/1/inativar").with(colaborador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("INATIVO"));

        mvc.perform(get("/api/disciplinas").param("status", "INATIVO").with(admin()))
                .andExpect(jsonPath("$", hasSize(1)));
    }
}
