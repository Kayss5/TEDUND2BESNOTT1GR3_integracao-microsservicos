package gradehorarios;

import gradehorarios.repository.DiaHorarioColaboradorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Fluxo completo da API com H2 em memória (sem PostgreSQL e sem Eureka)
@SpringBootTest
@ActiveProfiles("test")
class MsGradeHorariosApplicationTests {

    private static final String URL = "/api/horarios-colaborador";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DiaHorarioColaboradorRepository repository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        repository.deleteAllInBatch();
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void fluxoDaGradeDoColaborador() throws Exception {
        String segunda = corpo("SEGUNDA", "19:00", "20:40");

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(segunda))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.horarioInicio").value("19:00:00"))
                .andExpect(jsonPath("$.cadastradoPorNome").value("Coordenador"))
                .andExpect(jsonPath("$.dataCadastramento").isNotEmpty());

        // duplicado ATIVO → 409
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(segunda))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Regra de negócio violada"));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(corpo("TERCA", "19:00", "20:40")))
                .andExpect(status().isCreated());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(corpo("TERCA", "20:50", "22:30")))
                .andExpect(status().isCreated());

        mvc.perform(get(URL).param("semestre", "2099.1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].dia").value("SEGUNDA"));

        mvc.perform(patch(URL + "/inativacao-dia").param("semestre", "2099.1").param("dia", "TERCA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].status").value("INATIVO"));

        mvc.perform(get(URL).param("semestre", "2099.1").param("status", "ATIVO"))
                .andExpect(jsonPath("$", hasSize(1)));

        // após inativar, o mesmo horário pode ser cadastrado de novo
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(corpo("TERCA", "19:00", "20:40")))
                .andExpect(status().isCreated());

        // O histórico pode conter mais de um registro inativo do mesmo horário.
        mvc.perform(patch(URL + "/inativacao-dia").param("semestre", "2099.1").param("dia", "TERCA"))
                .andExpect(status().isOk());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(corpo("TERCA", "19:00", "20:40")))
                .andExpect(status().isCreated());
    }

    @Test
    void recusaFracoesDeSegundoAntesDeGravar() throws Exception {
        for (String[] horarios : List.of(
                new String[]{"07:00:00.1", "07:00:00.2"},
                new String[]{"07:00:00.1", "08:00"},
                new String[]{"07:00", "08:00:00.1"})) {
            mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                            .content(corpo("SABADO", horarios[0], horarios[1])))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.erros.horariosSemFracoesDeSegundo").exists());
        }
        assertEquals(0, repository.count());
    }

    @Test
    void preservaSegundosAoConsultarHorarioSalvo() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("SABADO", "07:00:01", "07:00:02")))
                .andExpect(status().isCreated());
        Long id = repository.findAll().getFirst().getId();
        mvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horarioInicio").value("07:00:01"))
                .andExpect(jsonPath("$.horarioFim").value("07:00:02"));
    }

    @Test
    void cadastrosSimultaneosCriamSomenteUmHorarioAtivo() throws Exception {
        int quantidade = 12;
        CountDownLatch prontos = new CountDownLatch(quantidade);
        CountDownLatch iniciar = new CountDownLatch(1);
        List<Future<Integer>> respostas = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(quantidade)) {
            try {
                for (int i = 0; i < quantidade; i++) {
                    respostas.add(executor.submit(() -> {
                        prontos.countDown();
                        assertTrue(iniciar.await(10, TimeUnit.SECONDS));
                        return mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                                        .content(corpo("SEXTA", "08:00", "09:00")))
                                .andReturn().getResponse().getStatus();
                    }));
                }
                assertTrue(prontos.await(10, TimeUnit.SECONDS));
            } finally {
                iniciar.countDown();
            }
            List<Integer> status = new ArrayList<>();
            for (Future<Integer> resposta : respostas) {
                status.add(resposta.get(20, TimeUnit.SECONDS));
            }
            assertEquals(1, status.stream().filter(codigo -> codigo == 201).count());
            assertEquals(quantidade - 1, status.stream().filter(codigo -> codigo == 409).count());
            assertEquals(1, repository.count());
        }
    }

    @Test
    void errosDeValidacaoENaoEncontrado() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"dia\":\"SEGUNDA\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.semestre").exists())
                .andExpect(jsonPath("$.erros.cadastradoPorId").exists());

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(corpo("DOMINGO", "08:00", "09:00")))
                .andExpect(status().isBadRequest());

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(corpo("QUARTA", "10:00", "08:00")))
                .andExpect(status().isConflict());

        mvc.perform(patch(URL + "/999999/inativar"))
                .andExpect(status().isNotFound());

        mvc.perform(patch(URL + "/inativacao-dia").param("dia", "SEGUNDA"))
                .andExpect(status().isBadRequest());

        mvc.perform(patch(URL + "/inativacao-dia").param("semestre", " ").param("dia", "SEGUNDA"))
                .andExpect(status().isBadRequest());
    }

    private static String corpo(String dia, String inicio, String fim) {
        return """
                {"dia":"%s","horarioInicio":"%s","horarioFim":"%s","semestre":"2099.1",
                 "cadastradoPorId":1,"cadastradoPorNome":"Coordenador"}
                """.formatted(dia, inicio, fim);
    }
}
