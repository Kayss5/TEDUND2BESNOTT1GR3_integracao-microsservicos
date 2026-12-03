package com.arq_software_project.apigateway.orquestracao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.springSecurity;

/**
 * Orquestrações do gateway: o que ele envia a cada microsserviço e as regras de acesso por perfil.
 * Os microsserviços são simulados (ServicosClient), então o teste não precisa do Eureka nem dos serviços.
 */
@SpringBootTest(properties = "eureka.client.enabled=false")
class OrquestracaoGatewayTest {

    @Autowired
    private ApplicationContext contexto;

    @MockitoBean
    private ServicosClient servicos;

    private WebTestClient cliente;

    @BeforeEach
    void configurar() {
        cliente = WebTestClient.bindToApplicationContext(contexto).apply(springSecurity()).configureClient().build();
        when(servicos.encaminhar(any(), any(), any(), any(), any()))
                .thenReturn(Mono.just(ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body("{}".getBytes())));
    }

    // ---------------------------------------------------------------- grade de horários

    @Test
    void gradeCadastraComOColaboradorDoToken() {
        cliente.mutateWith(usuario("COLABORADOR"))
                .post().uri("/api/horarios-colaborador").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("dia", "SEGUNDA", "horarioInicio", "19:00", "horarioFim", "21:30",
                        "semestre", "2027.1", "cadastradoPorId", 999))
                .exchange().expectStatus().isOk();

        Map<String, Object> corpo = corpoEnviado(HttpMethod.POST, "http://ms-grade-horarios/api/horarios-colaborador");
        assertThat(corpo).containsEntry("cadastradoPorId", 5L).containsEntry("cadastradoPorNome", "Ana Souza")
                .containsEntry("dia", "SEGUNDA");
    }

    @Test
    void usuarioNaoCadastraNaGradeMasConsegueLer() {
        cliente.mutateWith(usuario("USUARIO"))
                .post().uri("/api/horarios-colaborador").contentType(MediaType.APPLICATION_JSON).bodyValue(Map.of())
                .exchange().expectStatus().isForbidden();

        cliente.mutateWith(usuario("USUARIO"))
                .get().uri("/api/horarios-colaborador?semestre=2027.1")
                .exchange().expectStatus().isOk();
        verify(servicos).encaminhar(eq(HttpMethod.GET),
                eq(URI.create("http://ms-grade-horarios/api/horarios-colaborador?semestre=2027.1")), any(), isNull(), any());
    }

    // ---------------------------------------------------------------- disponibilidade

    @Test
    void disponibilidadeLevaODocenteDoTokenEAGradeAtivaDoDia() {
        when(servicos.buscarLista(any(), any(), eq("ms-grade-horarios"))).thenReturn(Mono.just(List.of(
                Map.of("id", 1, "dia", "SEGUNDA", "horarioInicio", "19:00:00", "horarioFim", "21:30:00",
                        "semestre", "2027.1", "status", "ATIVO", "cadastradoPorId", 2, "cadastradoPorNome", "Bia"))));

        cliente.mutateWith(usuario("USUARIO"))
                .post().uri("/api/horarios-usuario").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("dia", "SEGUNDA", "horarioInicio", "19:00", "horarioFim", "21:30", "semestre", "2027.1"))
                .exchange().expectStatus().isOk();

        ArgumentCaptor<URI> uriGrade = ArgumentCaptor.forClass(URI.class);
        verify(servicos).buscarLista(uriGrade.capture(), any(), eq("ms-grade-horarios"));
        assertThat(uriGrade.getValue().toString())
                .startsWith("http://ms-grade-horarios/api/horarios-colaborador?")
                .contains("semestre=2027.1").contains("dia=SEGUNDA").contains("status=ATIVO");

        Map<String, Object> corpo = corpoEnviado(HttpMethod.POST, "http://ms-disponibilidade/api/horarios-usuario");
        assertThat(corpo).containsEntry("docenteId", 5L).containsEntry("docenteNome", "Ana Souza")
                .containsEntry("docenteMatricula", "M5");
        assertThat(corpo.get("gradeAtiva")).isEqualTo(List.of(Map.of("dia", "SEGUNDA", "horarioInicio", "19:00:00",
                "horarioFim", "21:30:00", "semestre", "2027.1", "status", "ATIVO")));
    }

    @Test
    void minhasDisponibilidadesFiltraPeloDocenteDoToken() {
        cliente.mutateWith(usuario("USUARIO"))
                .get().uri("/api/horarios-usuario/minhas?semestre=2027.1")
                .exchange().expectStatus().isOk();

        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        verify(servicos).encaminhar(eq(HttpMethod.GET), uri.capture(), any(), isNull(), eq("ms-disponibilidade"));
        assertThat(uri.getValue().getPath()).isEqualTo("/api/horarios-usuario");
        assertThat(uri.getValue().getQuery()).contains("docenteId=5").contains("semestre=2027.1");
    }

    @Test
    void listaGeralDeDisponibilidadesSoParaColaborador() {
        cliente.mutateWith(usuario("USUARIO")).get().uri("/api/horarios-usuario")
                .exchange().expectStatus().isForbidden();
        cliente.mutateWith(usuario("COLABORADOR")).get().uri("/api/horarios-usuario?semestre=2027.1")
                .exchange().expectStatus().isOk();
    }

    // ---------------------------------------------------------------- interesses

    @Test
    void interesseLevaSiglaEDescricaoDaDisciplina() {
        when(servicos.buscarObjeto(eq(URI.create("http://ms-curso/api/disciplinas/50")), any(), eq("ms-curso"), any()))
                .thenReturn(Mono.just(Map.of("id", 50, "sigla", "ESW", "descricao", "Engenharia de Software", "status", "ATIVO")));

        cliente.mutateWith(usuario("USUARIO"))
                .post().uri("/api/interesses-disciplinas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("disciplinaId", 50, "prioridade", 1, "semestre", "2027.1"))
                .exchange().expectStatus().isOk();

        Map<String, Object> corpo = corpoEnviado(HttpMethod.POST, "http://ms-disponibilidade/api/interesses-disciplinas");
        assertThat(corpo).containsEntry("docenteId", 5L).containsEntry("disciplinaSigla", "ESW")
                .containsEntry("disciplinaDescricao", "Engenharia de Software").containsEntry("prioridade", 1);
    }

    @Test
    void interesseEmDisciplinaInativaResponde409() {
        when(servicos.buscarObjeto(any(), any(), eq("ms-curso"), any()))
                .thenReturn(Mono.just(Map.of("id", 50, "sigla", "ESW", "status", "INATIVO")));

        cliente.mutateWith(usuario("USUARIO"))
                .post().uri("/api/interesses-disciplinas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("disciplinaId", 50, "prioridade", 1, "semestre", "2027.1"))
                .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody().jsonPath("$.detail").isEqualTo("A disciplina ESW está inativa");
        verify(servicos, never()).encaminhar(any(), any(), any(), any(), any());
    }

    @Test
    void interesseSemDisciplinaResponde400() {
        cliente.mutateWith(usuario("USUARIO"))
                .post().uri("/api/interesses-disciplinas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("prioridade", 1))
                .exchange().expectStatus().isBadRequest()
                .expectBody().jsonPath("$.erros.disciplinaId").isEqualTo("A disciplina é obrigatória");
    }

    @Test
    void meusInteressesFiltraPeloDocenteDoToken() {
        cliente.mutateWith(usuario("USUARIO"))
                .get().uri("/api/interesses-disciplinas/meus?semestre=2027.1")
                .exchange().expectStatus().isOk();

        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        verify(servicos).encaminhar(eq(HttpMethod.GET), uri.capture(), any(), isNull(), eq("ms-disponibilidade"));
        assertThat(uri.getValue().getQuery()).contains("docenteId=5").contains("semestre=2027.1");
    }

    // ---------------------------------------------------------------- curso e docente (Centro Acadêmico)

    @Test
    void cursoLevaONomeDoCentroAcademicoValidado() {
        when(servicos.buscarObjeto(eq(URI.create("http://ms-instituicao/api/centros-academicos/10")), any(), any(), any()))
                .thenReturn(Mono.just(Map.of("id", 10, "nome", "CCET", "status", "ATIVO")));

        cliente.mutateWith(usuario("ADMINISTRADOR"))
                .post().uri("/api/cursos").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("sigla", "ADS", "descricao", "Análise", "turnos", List.of("NOTURNO"),
                        "coordenador", "Carlos", "centroAcademicoId", 10, "centroAcademicoNome", "nome falso"))
                .exchange().expectStatus().isOk();

        Map<String, Object> corpo = corpoEnviado(HttpMethod.POST, "http://ms-curso/api/cursos");
        assertThat(corpo).containsEntry("centroAcademicoNome", "CCET").containsEntry("sigla", "ADS");
    }

    @Test
    void cursoComCentroAcademicoInexistenteResponde404() {
        when(servicos.buscarObjeto(any(), any(), any(), any())).thenReturn(Mono.error(
                new OrquestracaoException(HttpStatus.NOT_FOUND, "Centro Acadêmico não encontrado: 99")));

        cliente.mutateWith(usuario("ADMINISTRADOR"))
                .put().uri("/api/cursos/1").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("sigla", "ADS", "centroAcademicoId", 99))
                .exchange().expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("Centro Acadêmico não encontrado: 99");
        verify(servicos, never()).encaminhar(any(), any(), any(), any(), any());
    }

    @Test
    void cursoSemCentroAcademicoSegueParaOServicoValidar() {
        cliente.mutateWith(usuario("ADMINISTRADOR"))
                .post().uri("/api/cursos").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("sigla", "ADS"))
                .exchange().expectStatus().isOk();

        verify(servicos, never()).buscarObjeto(any(), any(), any(), any());
        assertThat(corpoEnviado(HttpMethod.POST, "http://ms-curso/api/cursos")).doesNotContainKey("centroAcademicoNome");
    }

    @Test
    void docenteLevaONomeDoCentroAcademicoEInativarLevaOMotivo() {
        when(servicos.buscarObjeto(any(), any(), any(), any()))
                .thenReturn(Mono.just(Map.of("id", 10, "nome", "CCET", "status", "ATIVO")));

        cliente.mutateWith(usuario("ADMINISTRADOR"))
                .post().uri("/api/docentes").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("matricula", "2026001", "centroAcademicoId", 10))
                .exchange().expectStatus().isOk();
        assertThat(corpoEnviado(HttpMethod.POST, "http://ms-docente/api/docentes")).containsEntry("centroAcademicoNome", "CCET");

        cliente.mutateWith(usuario("ADMINISTRADOR"))
                .patch().uri("/api/docentes/3/inativar").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("motivoInatividade", "Aposentadoria"))
                .exchange().expectStatus().isOk();
        assertThat(corpoEnviado(HttpMethod.PATCH, "http://ms-docente/api/docentes/3/inativar"))
                .containsEntry("motivoInatividade", "Aposentadoria");
    }

    @Test
    void regrasDeAcessoDosDocentes() {
        cliente.mutateWith(usuario("USUARIO")).get().uri("/api/docentes").exchange().expectStatus().isForbidden();
        cliente.mutateWith(usuario("USUARIO")).get().uri("/api/docentes/lote?ids=1").exchange().expectStatus().isOk();
        cliente.mutateWith(usuario("COLABORADOR")).get().uri("/api/docentes").exchange().expectStatus().isOk();
        cliente.mutateWith(usuario("COLABORADOR")).post().uri("/api/docentes").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of()).exchange().expectStatus().isForbidden();
    }

    @Test
    void semTokenResponde401() {
        cliente.get().uri("/api/cursos").exchange().expectStatus().isUnauthorized();
    }

    // ---------------------------------------------------------------- utilitários

    private static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.JwtMutator usuario(String perfil) {
        return mockJwt()
                .jwt(jwt -> jwt.claim("id", 5).claim("nome", "Ana Souza").claim("matricula", "M5")
                        .claim("perfis", List.of(perfil)))
                .authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> corpoEnviado(HttpMethod metodo, String destino) {
        ArgumentCaptor<Object> corpo = ArgumentCaptor.forClass(Object.class);
        verify(servicos).encaminhar(eq(metodo), eq(URI.create(destino)), any(), corpo.capture(), any());
        return (Map<String, Object>) corpo.getValue();
    }
}
