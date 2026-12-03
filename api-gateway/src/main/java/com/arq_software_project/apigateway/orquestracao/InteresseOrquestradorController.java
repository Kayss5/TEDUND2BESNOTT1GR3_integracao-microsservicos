package com.arq_software_project.apigateway.orquestracao;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.Map;

/**
 * Interesse do docente em disciplinas (RF017). O front manda { disciplinaId, prioridade, semestre } e
 * lista "os meus" em /meus. O gateway informa o docente (token) e, depois de conferir no ms-curso que a
 * disciplina existe e está ATIVA (regra do monólito), envia a sigla e a descrição que o
 * ms-disponibilidade guarda.
 */
@RestController
@RequestMapping("/api/interesses-disciplinas")
public class InteresseOrquestradorController {

    private static final String MS_DISPONIBILIDADE = "ms-disponibilidade";
    private static final String MS_CURSO = "ms-curso";

    private final ServicosClient servicos;

    public InteresseOrquestradorController(ServicosClient servicos) {
        this.servicos = servicos;
    }

    @GetMapping
    public Mono<ResponseEntity<byte[]>> listar(ServerHttpRequest request) {
        return servicos.encaminhar(HttpMethod.GET, Requisicoes.destino(MS_DISPONIBILIDADE, request),
                Requisicoes.token(request), null, MS_DISPONIBILIDADE);
    }

    /** Interesses do docente logado no semestre (o ms-disponibilidade filtra por docenteId). */
    @GetMapping("/meus")
    public Mono<ResponseEntity<byte[]>> meus(@RequestParam(required = false) String semestre,
                                             ServerHttpRequest request) {
        return Requisicoes.usuarioLogado().flatMap(Requisicoes::idDoDocente).flatMap(docenteId -> {
            URI uri = ServicosClient.uri("http://" + MS_DISPONIBILIDADE + "/api/interesses-disciplinas",
                    Map.of("docenteId", String.valueOf(docenteId), "semestre", semestre == null ? "" : semestre));
            return servicos.encaminhar(HttpMethod.GET, uri, Requisicoes.token(request), null, MS_DISPONIBILIDADE);
        });
    }

    @PostMapping
    public Mono<ResponseEntity<byte[]>> cadastrar(@RequestBody(required = false) Map<String, Object> entrada,
                                                  ServerHttpRequest request) {
        String token = Requisicoes.token(request);
        Map<String, Object> corpo = Requisicoes.copia(entrada);
        Long disciplinaId = ServicosClient.paraLong(corpo.get("disciplinaId"));
        if (disciplinaId == null) {
            return Mono.error(new OrquestracaoException(HttpStatus.BAD_REQUEST, "Dados inválidos",
                    Map.of("disciplinaId", "A disciplina é obrigatória")));
        }
        return Requisicoes.usuarioLogado().flatMap(Requisicoes::idDoDocente).flatMap(docenteId -> {
            URI uri = ServicosClient.uri("http://" + MS_CURSO + "/api/disciplinas/" + disciplinaId);
            return servicos.buscarObjeto(uri, token, MS_CURSO, "Disciplina não encontrada: " + disciplinaId)
                    .flatMap(disciplina -> {
                        if (Requisicoes.inativo(disciplina)) {
                            return Mono.<ResponseEntity<byte[]>>error(new OrquestracaoException(HttpStatus.CONFLICT,
                                    "A disciplina " + disciplina.get("sigla") + " está inativa"));
                        }
                        corpo.put("docenteId", docenteId);
                        corpo.put("disciplinaSigla", disciplina.get("sigla"));
                        corpo.put("disciplinaDescricao", disciplina.get("descricao"));
                        return servicos.encaminhar(HttpMethod.POST, Requisicoes.destino(MS_DISPONIBILIDADE, request),
                                token, corpo, MS_DISPONIBILIDADE);
                    });
        });
    }
}
