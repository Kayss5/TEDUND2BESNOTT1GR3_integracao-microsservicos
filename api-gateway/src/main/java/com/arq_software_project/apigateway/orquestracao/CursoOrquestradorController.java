package com.arq_software_project.apigateway.orquestracao;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Cursos (RF004). O curso pertence a um Centro Acadêmico do ms-instituicao (RN004): o ms-curso guarda
 * só o id, e o gateway confere que o CA existe e envia o nome antes de cadastrar ou editar.
 * As disciplinas (/api/disciplinas) não precisam de orquestração e seguem pela rota do gateway.
 */
@RestController
@RequestMapping("/api/cursos")
public class CursoOrquestradorController {

    private static final String MS_CURSO = "ms-curso";

    private final ServicosClient servicos;
    private final ReferenciaCentroAcademico centroAcademico;

    public CursoOrquestradorController(ServicosClient servicos, ReferenciaCentroAcademico centroAcademico) {
        this.servicos = servicos;
        this.centroAcademico = centroAcademico;
    }

    // ---------------------------------------------------------------- repasse direto

    @GetMapping
    public Mono<ResponseEntity<byte[]>> listar(ServerHttpRequest request) {
        return repassar(HttpMethod.GET, request, null);
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> buscar(@PathVariable Long id, ServerHttpRequest request) {
        return repassar(HttpMethod.GET, request, null);
    }

    @GetMapping("/{id}/disciplinas")
    public Mono<ResponseEntity<byte[]>> disciplinas(@PathVariable Long id, ServerHttpRequest request) {
        return repassar(HttpMethod.GET, request, null);
    }

    @PatchMapping("/{id}/inativar")
    public Mono<ResponseEntity<byte[]>> inativar(@PathVariable Long id, ServerHttpRequest request) {
        return repassar(HttpMethod.PATCH, request, null);
    }

    // ---------------------------------------------------------------- com orquestração

    @PostMapping
    public Mono<ResponseEntity<byte[]>> cadastrar(@RequestBody(required = false) Map<String, Object> entrada,
                                                  ServerHttpRequest request) {
        return centroAcademico.completar(entrada, Requisicoes.token(request))
                .flatMap(corpo -> repassar(HttpMethod.POST, request, corpo));
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> editar(@PathVariable Long id,
                                               @RequestBody(required = false) Map<String, Object> entrada,
                                               ServerHttpRequest request) {
        return centroAcademico.completar(entrada, Requisicoes.token(request))
                .flatMap(corpo -> repassar(HttpMethod.PUT, request, corpo));
    }

    private Mono<ResponseEntity<byte[]>> repassar(HttpMethod metodo, ServerHttpRequest request, Object corpo) {
        return servicos.encaminhar(metodo, Requisicoes.destino(MS_CURSO, request), Requisicoes.token(request), corpo, MS_CURSO);
    }
}
