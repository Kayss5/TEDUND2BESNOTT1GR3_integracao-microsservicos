package com.arq_software_project.apigateway.orquestracao;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Orquestração do Mapa Final (item 8). O front manda só { diaHorarioUsuarioId, disciplinaId }, como no
 * monólito. O gateway valida a regra 8.1.1 (disponibilidade, docente e disciplina existem e estão
 * ATIVOS) consultando os serviços donos, monta o corpo completo e só então chama o ms-mapa-final.
 *
 * Todas as rotas de /api/mapa-final passam por este controller (as que não precisam de orquestração
 * são apenas repassadas): um controller anotado tem prioridade sobre as rotas do gateway, e um
 * mapeamento parcial do mesmo caminho causaria 405 nos métodos que ele não declara.
 */
@RestController
@RequestMapping("/api/mapa-final")
public class MapaFinalOrquestradorController {

    private static final String MS_MAPA_FINAL = "ms-mapa-final";
    private static final String MS_DISPONIBILIDADE = "ms-disponibilidade";
    private static final String MS_DOCENTE = "ms-docente";
    private static final String MS_CURSO = "ms-curso";

    private final ServicosClient servicos;

    public MapaFinalOrquestradorController(ServicosClient servicos) {
        this.servicos = servicos;
    }

    // ---------------------------------------------------------------- repasse direto

    @GetMapping
    public Mono<ResponseEntity<byte[]>> listar(ServerHttpRequest request) {
        return repassar(HttpMethod.GET, request);
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> buscar(@PathVariable Long id, ServerHttpRequest request) {
        return repassar(HttpMethod.GET, request);
    }

    @PatchMapping("/{id}/inativar")
    public Mono<ResponseEntity<byte[]>> inativar(@PathVariable Long id, ServerHttpRequest request) {
        return repassar(HttpMethod.PATCH, request);
    }

    // ---------------------------------------------------------------- com orquestração

    @PostMapping
    public Mono<ResponseEntity<byte[]>> cadastrar(@RequestBody(required = false) Map<String, Object> entrada,
                                                  ServerHttpRequest request) {
        String token = token(request);
        return corpoCompleto(entrada, token)
                .flatMap(corpo -> servicos.encaminhar(HttpMethod.POST, destino(request), token, corpo, MS_MAPA_FINAL));
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> editar(@PathVariable Long id,
                                               @RequestBody(required = false) Map<String, Object> entrada,
                                               ServerHttpRequest request) {
        String token = token(request);
        return corpoCompleto(entrada, token)
                .flatMap(corpo -> servicos.encaminhar(HttpMethod.PUT, destino(request), token, corpo, MS_MAPA_FINAL));
    }

    @PatchMapping("/{id}/ativar")
    public Mono<ResponseEntity<byte[]>> ativar(@PathVariable Long id, ServerHttpRequest request) {
        String token = token(request);
        URI registro = ServicosClient.uri("http://" + MS_MAPA_FINAL + "/api/mapa-final/" + id);
        return servicos.buscarObjeto(registro, token, MS_MAPA_FINAL, "Registro do mapa final não encontrado")
                .flatMap(existente -> corpoCompleto(existente, token))
                // As validações 1 a 3 valem também para reativar; o ms-mapa-final reativa sem corpo.
                .flatMap(validado -> servicos.encaminhar(HttpMethod.PATCH, destino(request), token, null, MS_MAPA_FINAL));
    }

    // ---------------------------------------------------------------- regra 8.1.1

    /**
     * Valida disponibilidade, docente e disciplina (nessa ordem) e devolve o corpo que o
     * ms-mapa-final espera. Usa apenas diaHorarioUsuarioId e disciplinaId da entrada.
     */
    private Mono<Map<String, Object>> corpoCompleto(Map<String, Object> entrada, String token) {
        Long disponibilidadeId = entrada == null ? null : ServicosClient.paraLong(entrada.get("diaHorarioUsuarioId"));
        Long disciplinaId = entrada == null ? null : ServicosClient.paraLong(entrada.get("disciplinaId"));

        Map<String, String> erros = new LinkedHashMap<>();
        if (disponibilidadeId == null) {
            erros.put("diaHorarioUsuarioId", "A disponibilidade do docente é obrigatória");
        }
        if (disciplinaId == null) {
            erros.put("disciplinaId", "A disciplina é obrigatória");
        }
        if (!erros.isEmpty()) {
            return Mono.<Map<String, Object>>error(new OrquestracaoException(HttpStatus.BAD_REQUEST, "Dados inválidos", erros));
        }

        URI uriDisponibilidade = ServicosClient.uri(
                "http://" + MS_DISPONIBILIDADE + "/api/horarios-usuario/" + disponibilidadeId);

        return servicos.buscarObjeto(uriDisponibilidade, token, MS_DISPONIBILIDADE, "Disponibilidade não encontrada")
                .<Map<String, Object>>flatMap(disponibilidade -> {
                    if (inativo(disponibilidade)) {
                        return Mono.<Map<String, Object>>error(new OrquestracaoException(
                                HttpStatus.CONFLICT, "A disponibilidade escolhida está inativa"));
                    }
                    Long docenteId = ServicosClient.paraLong(disponibilidade.get("docenteId"));
                    return buscarDocente(docenteId, token)
                            .<Map<String, Object>>flatMap(docente -> {
                                if (inativo(docente)) {
                                    return Mono.<Map<String, Object>>error(new OrquestracaoException(
                                            HttpStatus.CONFLICT, "O docente está inativo"));
                                }
                                return buscarDisciplina(disciplinaId, token)
                                        .<Map<String, Object>>flatMap(disciplina -> {
                                            if (inativo(disciplina)) {
                                                return Mono.<Map<String, Object>>error(new OrquestracaoException(
                                                        HttpStatus.CONFLICT, "A disciplina está inativa"));
                                            }
                                            return Mono.just(montarCorpo(disponibilidadeId, disciplinaId,
                                                    docenteId, disponibilidade, docente, disciplina));
                                        });
                            });
                });
    }

    private Mono<Map<String, Object>> buscarDocente(Long docenteId, String token) {
        if (docenteId == null) {
            return Mono.<Map<String, Object>>error(new OrquestracaoException(HttpStatus.NOT_FOUND, "Docente não encontrado"));
        }
        // /lote vale para qualquer usuário logado e devolve id, matricula, nomeCompleto e status.
        URI uri = ServicosClient.uri("http://" + MS_DOCENTE + "/api/docentes/lote",
                Map.of("ids", String.valueOf(docenteId)));
        return servicos.buscarLista(uri, token, MS_DOCENTE)
                .<Map<String, Object>>flatMap(docentes -> docentes.stream()
                        .filter(d -> docenteId.equals(ServicosClient.paraLong(d.get("id"))))
                        .findFirst()
                        .map(d -> Mono.just(d))
                        .orElseGet(() -> Mono.<Map<String, Object>>error(
                                new OrquestracaoException(HttpStatus.NOT_FOUND, "Docente não encontrado"))));
    }

    private Mono<Map<String, Object>> buscarDisciplina(Long disciplinaId, String token) {
        URI uri = ServicosClient.uri("http://" + MS_CURSO + "/api/disciplinas/" + disciplinaId);
        return servicos.buscarObjeto(uri, token, MS_CURSO, "Disciplina não encontrada");
    }

    private static Map<String, Object> montarCorpo(Long disponibilidadeId, Long disciplinaId, Long docenteId,
                                                   Map<String, Object> disponibilidade,
                                                   Map<String, Object> docente,
                                                   Map<String, Object> disciplina) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("diaHorarioUsuarioId", disponibilidadeId);
        corpo.put("disciplinaId", disciplinaId);
        corpo.put("docenteId", docenteId);
        corpo.put("semestre", disponibilidade.get("semestre"));
        corpo.put("dia", disponibilidade.get("dia"));
        corpo.put("horarioInicio", disponibilidade.get("horarioInicio"));
        corpo.put("horarioFim", disponibilidade.get("horarioFim"));
        corpo.put("docenteNome", docente.get("nomeCompleto"));
        corpo.put("matricula", docente.get("matricula"));
        corpo.put("disciplinaSigla", disciplina.get("sigla"));
        corpo.put("disciplinaDescricao", disciplina.get("descricao"));
        return corpo;
    }

    private static boolean inativo(Map<String, Object> registro) {
        Object status = registro.get("status");
        return "INATIVO".equals(status) || "INATIVA".equals(status);
    }

    // ---------------------------------------------------------------- utilitários

    private Mono<ResponseEntity<byte[]>> repassar(HttpMethod metodo, ServerHttpRequest request) {
        return servicos.encaminhar(metodo, destino(request), token(request), null, MS_MAPA_FINAL);
    }

    /** Mesmo caminho e query string da requisição do front, só que no ms-mapa-final. */
    private static URI destino(ServerHttpRequest request) {
        String consulta = request.getURI().getRawQuery();
        return URI.create("http://" + MS_MAPA_FINAL + request.getURI().getRawPath()
                + (consulta == null ? "" : "?" + consulta));
    }

    private static String token(ServerHttpRequest request) {
        List<String> valores = request.getHeaders().get(HttpHeaders.AUTHORIZATION);
        return valores == null || valores.isEmpty() ? null : valores.get(0);
    }
}
