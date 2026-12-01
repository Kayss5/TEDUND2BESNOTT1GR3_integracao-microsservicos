package com.arq_software_project.docente;

import com.arq_software_project.docente.client.CredencialDtos;
import com.arq_software_project.docente.client.SegurancaClient;
import com.arq_software_project.docente.entity.Docente;
import com.arq_software_project.docente.repository.DocenteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Serviço inteiro (segurança real + H2 + transação real). Só o cliente HTTP do ms-seguranca é simulado.
@SpringBootTest
@AutoConfigureMockMvc
class DocenteIntegracaoTest {

    private static final String CHAVE = "chave-interna-de-teste-123";
    private static final String NOVO_DOCENTE = """
            {"matricula": "2026010", "nomeCompleto": "Ana Souza", "email": "ana@ucsal.br",
             "telefone": "71999990000", "senha": "senha1234", "centroAcademicoId": 1}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DocenteRepository repository;

    @MockitoBean
    private SegurancaClient segurancaClient;

    @BeforeEach
    void limpar() {
        repository.deleteAll();
    }

    @Test
    void semTokenResponde401() throws Exception {
        mockMvc.perform(get("/api/docentes")).andExpect(status().isUnauthorized());
    }

    @Test
    void permissoesPorPerfilSaoAsMesmasDoMonolito() throws Exception {
        mockMvc.perform(get("/api/docentes").with(perfil("USUARIO"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/docentes").with(perfil("COLABORADOR"))).andExpect(status().isOk());
        mockMvc.perform(post("/api/docentes").with(perfil("COLABORADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(NOVO_DOCENTE))
                .andExpect(status().isForbidden());
        // Resumo em lote: qualquer usuário logado
        mockMvc.perform(get("/api/docentes/lote").param("ids", "1,2").with(perfil("USUARIO")))
                .andExpect(status().isOk());
    }

    @Test
    void cadastroGravaODocenteECriaACredencialNoMsSeguranca() throws Exception {
        mockMvc.perform(post("/api/docentes").with(perfil("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(NOVO_DOCENTE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.matricula").value("2026010"))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.senha").doesNotExist());

        Docente salvo = repository.findByMatriculaIgnoreCase("2026010").orElseThrow();
        ArgumentCaptor<CredencialDtos.NovaCredencial> enviada = ArgumentCaptor.forClass(CredencialDtos.NovaCredencial.class);
        verify(segurancaClient).criar(enviada.capture());
        assertEquals(salvo.getId(), enviada.getValue().docenteId());
        assertEquals("senha1234", enviada.getValue().senha());
        assertEquals(Set.of("COLABORADOR", "USUARIO"),
                Set.copyOf(enviada.getValue().perfis().stream().map(Enum::name).toList()));
    }

    @Test
    void msSegurancaForaDoArDesfazOCadastroEExecutaACompensacao() throws Exception {
        doThrow(new ResourceAccessException("Connection refused")).when(segurancaClient).criar(any());

        mockMvc.perform(post("/api/docentes").with(perfil("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(NOVO_DOCENTE))
                .andExpect(status().isServiceUnavailable());

        // Rollback: nada ficou gravado aqui
        assertEquals(0, repository.count());
        // Compensação: pede ao ms-seguranca para apagar a credencial, caso tenha sido criada
        verify(segurancaClient).excluir(anyLong());
    }

    @Test
    void recusaDoMsSegurancaViraConflitoESemDocenteGravado() throws Exception {
        doThrow(HttpClientErrorException.create(HttpStatus.CONFLICT, "Conflict", HttpHeaders.EMPTY,
                "{}".getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8))
                .when(segurancaClient).criar(any());

        mockMvc.perform(post("/api/docentes").with(perfil("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content(NOVO_DOCENTE))
                .andExpect(status().isConflict());
        assertEquals(0, repository.count());
    }

    @Test
    void inativacaoBloqueiaOLoginNoMsSeguranca() throws Exception {
        mockMvc.perform(post("/api/docentes").with(perfil("ADMINISTRADOR"))
                .contentType(MediaType.APPLICATION_JSON).content(NOVO_DOCENTE));
        Long id = repository.findByMatriculaIgnoreCase("2026010").orElseThrow().getId();

        mockMvc.perform(patch("/api/docentes/" + id + "/inativar").with(perfil("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivoInatividade\": \"Afastamento\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INATIVO"));

        verify(segurancaClient).alterarStatus(id, new CredencialDtos.StatusCredencial(false));
    }

    @Test
    void falhaNaInativacaoNoMsSegurancaMantemODocenteAtivo() throws Exception {
        mockMvc.perform(post("/api/docentes").with(perfil("ADMINISTRADOR"))
                .contentType(MediaType.APPLICATION_JSON).content(NOVO_DOCENTE));
        Long id = repository.findByMatriculaIgnoreCase("2026010").orElseThrow().getId();
        doThrow(new ResourceAccessException("timeout")).when(segurancaClient).alterarStatus(anyLong(), any());

        mockMvc.perform(patch("/api/docentes/" + id + "/inativar").with(perfil("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivoInatividade\": \"Afastamento\"}"))
                .andExpect(status().isServiceUnavailable());

        assertEquals("ATIVO", repository.findById(id).orElseThrow().getStatus().name());
    }

    @Test
    void resumoInternoExigeChaveDeServico() throws Exception {
        mockMvc.perform(post("/api/docentes").with(perfil("ADMINISTRADOR"))
                .contentType(MediaType.APPLICATION_JSON).content(NOVO_DOCENTE));
        Long id = repository.findByMatriculaIgnoreCase("2026010").orElseThrow().getId();

        mockMvc.perform(get("/internal/docentes/" + id + "/resumo")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/internal/docentes/" + id + "/resumo").with(perfil("ADMINISTRADOR")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/internal/docentes/" + id + "/resumo").header("X-Internal-Key", CHAVE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeCompleto").value("Ana Souza"))
                .andExpect(jsonPath("$.email").doesNotExist());
        verify(segurancaClient, never()).excluir(anyLong());
    }

    private static RequestPostProcessor perfil(String perfil) {
        return jwt().jwt(j -> j.claim("id", 99L).claim("perfis", java.util.List.of(perfil)))
                .authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
