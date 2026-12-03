package ucsal.ms_relatorios;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ucsal.ms_relatorios.model.repository.RelatorioEmitidoRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Contrato HTTP usado pelo API Gateway e gravação do histórico no banco do serviço
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RelatorioControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RelatorioEmitidoRepository repository;

    @Test
    void estruturaRespondeNoFormatoDoMonolitoEFicaNoHistorico() throws Exception {
        repository.deleteAll();
        String corpo = """
                {
                  "emitidoPor": "admin@ucsal.br",
                  "ies": [{ "id": 1, "sigla": "UCSAL", "nome": "Católica do Salvador", "status": "ATIVO" }],
                  "centrosAcademicos": [{ "id": 10, "nome": "CCET", "status": "ATIVO", "iesId": 1,
                                         "iesNome": "campo a mais", "dataCadastramento": "2026-01-01T10:00:00" }],
                  "cursos": [{ "id": 100, "sigla": "ADS", "descricao": "Análise e Desenvolvimento",
                               "status": "ATIVO", "centroAcademicoId": 10 }]
                }
                """;

        mvc.perform(post("/api/relatorios/administrador/estrutura")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emitidoPor").value("admin@ucsal.br"))
                .andExpect(jsonPath("$.dataEmissao").exists())
                .andExpect(jsonPath("$.instituicoes[0].sigla").value("UCSAL"))
                .andExpect(jsonPath("$.instituicoes[0].centrosAcademicos[0].nome").value("CCET"))
                .andExpect(jsonPath("$.instituicoes[0].centrosAcademicos[0].cursos[0].sigla").value("ADS"));

        Long id = repository.findAll().getFirst().getId();

        mvc.perform(get("/api/relatorios/emitidos").param("tipo", "ESTRUTURA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tipo").value("ESTRUTURA"))
                .andExpect(jsonPath("$[0].emitidoPor").value("admin@ucsal.br"));

        mvc.perform(get("/api/relatorios/emitidos/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo.instituicoes[0].sigla").value("UCSAL"));
    }

    @Test
    void horarioSemDiaResponde400ComOCampoComErro() throws Exception {
        String corpo = """
                {
                  "semestre": "2027.1",
                  "horarios": [{ "id": 1, "docenteId": 1, "horarioInicio": "19:00", "horarioFim": "21:00" }]
                }
                """;

        mvc.perform(post("/api/relatorios/colaborador/dias-horarios")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros['horarios[0].dia']").value("O dia é obrigatório"));
    }

    @Test
    void diasHorariosAceitaOFormatoDaGradeDeHorarios() throws Exception {
        // Exatamente como o ms-grade-horarios devolve: quem cadastrou vem em "cadastradoPorId"
        String corpo = """
                {
                  "semestre": "2027.1",
                  "horarios": [{ "id": 7, "dia": "SEGUNDA", "horarioInicio": "19:00:00", "horarioFim": "21:30:00",
                                 "semestre": "2027.1", "status": "ATIVO", "cadastradoPorId": 1,
                                 "cadastradoPorNome": "Ana", "dataCadastramento": "2026-12-01T10:00:00" }],
                  "docentes": [{ "id": 1, "matricula": "M1", "nomeCompleto": "Ana Souza", "status": "ATIVO" }]
                }
                """;

        mvc.perform(post("/api/relatorios/colaborador/dias-horarios")
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dias[0].dia").value("SEGUNDA"))
                .andExpect(jsonPath("$.dias[0].horarios[0].id").value(7))
                .andExpect(jsonPath("$.dias[0].horarios[0].cadastradoPor").value("Ana Souza"));
    }

    @Test
    void relatorioDoUsuarioExigeODocente() throws Exception {
        mvc.perform(post("/api/relatorios/usuario").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"emitidoPor\": \"ana@ucsal.br\", \"semestre\": \"2027.1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.docente").value("O docente é obrigatório"));
    }

    @Test
    void relatorioEmitidoInexistenteResponde404() throws Exception {
        mvc.perform(get("/api/relatorios/emitidos/999"))
                .andExpect(status().isNotFound());
    }
}
