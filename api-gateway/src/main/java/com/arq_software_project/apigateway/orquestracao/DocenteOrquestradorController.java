package com.arq_software_project.apigateway.orquestracao;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Docentes (RF005). O docente pertence a um Centro Acadêmico do ms-instituicao (RN005): o ms-docente
 * guarda só o id, e o gateway confere que o CA existe e envia o nome antes de cadastrar ou editar
 * (com isso o ms-docente não precisa chamar o ms-instituicao).
 */
@RestController
@RequestMapping("/api/docentes")
public class DocenteOrquestradorController {

    private static final String MS_DOCENTE = "ms-docente";

    private final ServicosClient servicos;
    private final ReferenciaCentroAcademico centroAcademico;

    public DocenteOrquestradorController(ServicosClient servicos, ReferenciaCentroAcademico centroAcademico) {
        this.servicos = servicos;
        this.centroAcademico = centroAcademico;
    }

    // ---------------------------------------------------------------- repasse direto

    @GetMapping
    public Mono<ResponseEntity<byte[]>> listar(ServerHttpRequest request) {
        return repassar(HttpMethod.GET, request, null);
    }

    @GetMapping("/lote")
    public Mono<ResponseEntity<byte[]>> lote(ServerHttpRequest request) {
        return repassar(HttpMethod.GET, request, null);
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> buscar(@PathVariable Long id, ServerHttpRequest request) {
        return repassar(HttpMethod.GET, request, null);
    }

    /** Leva junto o corpo { motivoInatividade } que o front envia. */
    @PatchMapping("/{id}/inativar")
    public Mono<ResponseEntity<byte[]>> inativar(@PathVariable Long id,
                                                 @RequestBody(required = false) Map<String, Object> entrada,
                                                 ServerHttpRequest request) {
        return repassar(HttpMethod.PATCH, request, entrada);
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
        return servicos.encaminhar(metodo, Requisicoes.destino(MS_DOCENTE, request), Requisicoes.token(request), corpo, MS_DOCENTE);
    }
}
