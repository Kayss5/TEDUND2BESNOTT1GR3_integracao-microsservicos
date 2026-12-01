package ucsal.ms_mapa_final;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Verifica o contrato HTTP que o API Gateway usa
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MapaFinalControllerTest {

    private static final String CORPO = """
            {
              "diaHorarioUsuarioId": 10,
              "disciplinaId": 5,
              "docenteId": 1,
              "semestre": "2027.1",
              "dia": "SEGUNDA",
              "horarioInicio": "19:00",
              "horarioFim": "21:00",
              "docenteNome": "Ana Souza",
              "matricula": "M1",
              "disciplinaSigla": "ESW",
              "disciplinaDescricao": "Engenharia de Software"
            }
            """;

    @Autowired
    private MockMvc mvc;

    @Test
    void cadastraEListaNoMesmoFormatoDoMonolito() throws Exception {
        mvc.perform(post("/api/mapa-final").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.dia").value("SEGUNDA"))
                .andExpect(jsonPath("$.docenteNome").value("Ana Souza"));

        mvc.perform(get("/api/mapa-final").param("semestre", "2027.1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].diaHorarioUsuarioId").value(10))
                .andExpect(jsonPath("$[0].disciplinaSigla").value("ESW"));
    }

    @Test
    void horarioOcupadoResponde409() throws Exception {
        mvc.perform(post("/api/mapa-final").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/mapa-final").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Esse horário do docente já está ocupado no Mapa Final"));
    }

    @Test
    void corpoSemCamposObrigatoriosResponde400() throws Exception {
        mvc.perform(post("/api/mapa-final").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"diaHorarioUsuarioId\": 10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.disciplinaId").exists())
                .andExpect(jsonPath("$.erros.docenteId").exists());
    }

    @Test
    void listarSemSemestreResponde400() throws Exception {
        mvc.perform(get("/api/mapa-final"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void idInexistenteResponde404() throws Exception {
        mvc.perform(patch("/api/mapa-final/999/inativar"))
                .andExpect(status().isNotFound());
    }
}
