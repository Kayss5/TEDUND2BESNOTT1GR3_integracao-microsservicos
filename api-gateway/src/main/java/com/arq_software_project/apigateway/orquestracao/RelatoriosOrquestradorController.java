package com.arq_software_project.apigateway.orquestracao;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Orquestração dos relatórios. O front faz GET aqui, como no monólito; o gateway busca os dados nos
 * serviços donos e faz POST no mesmo caminho do ms-relatorios, que monta o relatório ligando os
 * registros pelos ids (o JOIN que era do banco). O histórico (/api/relatorios/emitidos/**) não passa
 * por aqui: é repassado direto pela rota do gateway.
 */
@RestController
@RequestMapping("/api/relatorios")
public class RelatoriosOrquestradorController {

    private static final String MS_RELATORIOS = "ms-relatorios";
    private static final String MS_INSTITUICAO = "ms-instituicao";
    private static final String MS_CURSO = "ms-curso";
    private static final String MS_DOCENTE = "ms-docente";
    private static final String MS_GRADE = "ms-grade-horarios";
    private static final String MS_DISPONIBILIDADE = "ms-disponibilidade";

    private final ServicosClient servicos;

    public RelatoriosOrquestradorController(ServicosClient servicos) {
        this.servicos = servicos;
    }

    /** 5.1 IES -> Centro Acadêmico -> Curso. */
    @GetMapping("/administrador/estrutura")
    public Mono<ResponseEntity<byte[]>> estrutura(ServerHttpRequest request) {
        String token = token(request);
        return autenticacao().flatMap(auth -> Mono.zip(
                        servicos.buscarLista(url(MS_INSTITUICAO, "/api/ies"), token, MS_INSTITUICAO),
                        servicos.buscarLista(url(MS_INSTITUICAO, "/api/centros-academicos"), token, MS_INSTITUICAO),
                        servicos.buscarLista(url(MS_CURSO, "/api/cursos"), token, MS_CURSO))
                .flatMap(dados -> {
                    Map<String, Object> corpo = new LinkedHashMap<>();
                    corpo.put("emitidoPor", auth.getName());
                    corpo.put("ies", dados.getT1());
                    corpo.put("centrosAcademicos", dados.getT2());
                    corpo.put("cursos", dados.getT3());
                    return emitir(request, token, corpo);
                }));
    }

    /** 5.2 Docentes com o Centro Acadêmico. */
    @GetMapping("/administrador/docentes")
    public Mono<ResponseEntity<byte[]>> docentes(ServerHttpRequest request) {
        String token = token(request);
        return autenticacao().flatMap(auth -> Mono.zip(
                        servicos.buscarLista(url(MS_DOCENTE, "/api/docentes"), token, MS_DOCENTE),
                        servicos.buscarLista(url(MS_INSTITUICAO, "/api/centros-academicos"), token, MS_INSTITUICAO))
                .flatMap(dados -> {
                    Map<String, Object> corpo = new LinkedHashMap<>();
                    corpo.put("emitidoPor", auth.getName());
                    corpo.put("docentes", dados.getT1());
                    corpo.put("centrosAcademicos", dados.getT2());
                    return emitir(request, token, corpo);
                }));
    }

    /** RF014: grade de dias e horários do colaborador. */
    @GetMapping("/colaborador/dias-horarios")
    public Mono<ResponseEntity<byte[]>> diasHorarios(ServerHttpRequest request) {
        String token = token(request);
        String semestre = parametro(request, "semestre");
        String status = parametro(request, "status");
        URI horarios = ServicosClient.uri("http://" + MS_GRADE + "/api/horarios-colaborador",
                Map.of("semestre", nulo(semestre), "status", nulo(status)));
        return autenticacao().flatMap(auth -> Mono.zip(
                        servicos.buscarLista(horarios, token, MS_GRADE),
                        servicos.buscarLista(url(MS_DOCENTE, "/api/docentes"), token, MS_DOCENTE))
                .flatMap(dados -> {
                    Map<String, Object> corpo = new LinkedHashMap<>();
                    corpo.put("semestre", semestre);
                    corpo.put("status", status);
                    corpo.put("emitidoPor", auth.getName());
                    corpo.put("horarios", dados.getT1());
                    corpo.put("docentes", dados.getT2());
                    return emitir(request, token, corpo);
                }));
    }

    /** RF015: mapa de disponibilidade. */
    @GetMapping("/colaborador/mapa-disponibilidade")
    public Mono<ResponseEntity<byte[]>> mapaDisponibilidade(ServerHttpRequest request) {
        String token = token(request);
        String semestre = parametro(request, "semestre");
        URI disponibilidades = ServicosClient.uri("http://" + MS_DISPONIBILIDADE + "/api/horarios-usuario",
                Map.of("semestre", nulo(semestre)));
        URI interesses = ServicosClient.uri("http://" + MS_DISPONIBILIDADE + "/api/interesses-disciplinas",
                Map.of("semestre", nulo(semestre)));
        return autenticacao().flatMap(auth -> Mono.zip(
                        servicos.buscarLista(disponibilidades, token, MS_DISPONIBILIDADE),
                        servicos.buscarLista(interesses, token, MS_DISPONIBILIDADE),
                        servicos.buscarLista(url(MS_DOCENTE, "/api/docentes"), token, MS_DOCENTE),
                        servicos.buscarLista(url(MS_CURSO, "/api/disciplinas"), token, MS_CURSO))
                .flatMap(dados -> {
                    Map<String, Object> corpo = new LinkedHashMap<>();
                    corpo.put("semestre", semestre);
                    corpo.put("emitidoPor", auth.getName());
                    corpo.put("disponibilidades", dados.getT1());
                    corpo.put("interesses", dados.getT2());
                    corpo.put("docentes", dados.getT3());
                    corpo.put("disciplinas", dados.getT4());
                    return emitir(request, token, corpo);
                }));
    }

    /** RF018: relatório do docente logado (o id vem do claim "id" do token). */
    @GetMapping("/usuario")
    public Mono<ResponseEntity<byte[]>> usuario(ServerHttpRequest request) {
        String token = token(request);
        String semestre = parametro(request, "semestre");
        return autenticacao().flatMap(auth -> {
            Long docenteId = docenteLogado(auth);
            if (docenteId == null) {
                return Mono.<ResponseEntity<byte[]>>error(new OrquestracaoException(
                        HttpStatus.UNAUTHORIZED, "O token não identifica o docente"));
            }
            URI docente = ServicosClient.uri("http://" + MS_DOCENTE + "/api/docentes/lote",
                    Map.of("ids", String.valueOf(docenteId)));
            URI disponibilidades = ServicosClient.uri("http://" + MS_DISPONIBILIDADE + "/api/horarios-usuario",
                    Map.of("semestre", nulo(semestre), "docenteId", String.valueOf(docenteId)));
            URI interesses = ServicosClient.uri("http://" + MS_DISPONIBILIDADE + "/api/interesses-disciplinas",
                    Map.of("semestre", nulo(semestre), "docenteId", String.valueOf(docenteId)));
            return Mono.zip(
                            servicos.buscarLista(docente, token, MS_DOCENTE),
                            servicos.buscarLista(disponibilidades, token, MS_DISPONIBILIDADE),
                            servicos.buscarLista(interesses, token, MS_DISPONIBILIDADE),
                            servicos.buscarLista(url(MS_CURSO, "/api/disciplinas"), token, MS_CURSO))
                    .flatMap(dados -> {
                        if (dados.getT1().isEmpty()) {
                            return Mono.<ResponseEntity<byte[]>>error(new OrquestracaoException(
                                    HttpStatus.NOT_FOUND, "Docente não encontrado"));
                        }
                        Map<String, Object> corpo = new LinkedHashMap<>();
                        corpo.put("emitidoPor", auth.getName());
                        corpo.put("semestre", semestre);
                        corpo.put("docente", dados.getT1().get(0));
                        corpo.put("disponibilidades", dados.getT2());
                        corpo.put("interesses", dados.getT3());
                        corpo.put("disciplinas", dados.getT4());
                        return emitir(request, token, corpo);
                    });
        });
    }

    // ---------------------------------------------------------------- utilitários

    /** POST no mesmo caminho do ms-relatorios (a query string do front não é repassada). */
    private Mono<ResponseEntity<byte[]>> emitir(ServerHttpRequest request, String token, Map<String, Object> corpo) {
        URI destino = ServicosClient.uri("http://" + MS_RELATORIOS + request.getURI().getRawPath());
        return servicos.encaminhar(HttpMethod.POST, destino, token, corpo, MS_RELATORIOS);
    }

    private static Mono<Authentication> autenticacao() {
        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .switchIfEmpty(Mono.error(new OrquestracaoException(HttpStatus.UNAUTHORIZED, "Não autenticado")));
    }

    private static Long docenteLogado(Authentication auth) {
        if (auth.getPrincipal() instanceof Jwt jwt) {
            return ServicosClient.paraLong(jwt.getClaim("id"));
        }
        return null;
    }

    private static URI url(String servico, String caminho) {
        return ServicosClient.uri("http://" + servico + caminho);
    }

    private static String parametro(ServerHttpRequest request, String nome) {
        return request.getQueryParams().getFirst(nome);
    }

    /** Map.of não aceita null; o ServicosClient ignora valores em branco. */
    private static String nulo(String valor) {
        return valor == null ? "" : valor;
    }

    private static String token(ServerHttpRequest request) {
        List<String> valores = request.getHeaders().get(HttpHeaders.AUTHORIZATION);
        return valores == null || valores.isEmpty() ? null : valores.get(0);
    }
}
