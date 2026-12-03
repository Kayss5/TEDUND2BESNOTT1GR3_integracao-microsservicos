package com.arq_software_project.apigateway.orquestracao;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Grade de horários do colaborador (RF010 / RF011). O front manda só { dia, horarioInicio,
 * horarioFim, semestre }, como no monólito. O ms-grade-horarios exige saber quem cadastrou
 * (cadastradoPorId / cadastradoPorNome): o gateway preenche com o usuário logado (claims do token).
 *
 * Todas as rotas de /api/horarios-colaborador passam por aqui (as demais são só repassadas), porque um
 * controller tem prioridade sobre as rotas do gateway e um mapeamento parcial causaria 405.
 */
@RestController
@RequestMapping("/api/horarios-colaborador")
public class GradeHorariosOrquestradorController {

    private static final String MS_GRADE = "ms-grade-horarios";

    private final ServicosClient servicos;

    public GradeHorariosOrquestradorController(ServicosClient servicos) {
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

    @PatchMapping("/inativacao-dia")
    public Mono<ResponseEntity<byte[]>> inativarDia(ServerHttpRequest request) {
        return repassar(HttpMethod.PATCH, request);
    }

    // ---------------------------------------------------------------- com orquestração

    @PostMapping
    public Mono<ResponseEntity<byte[]>> cadastrar(@RequestBody(required = false) Map<String, Object> entrada,
                                                  ServerHttpRequest request) {
        return Requisicoes.usuarioLogado().flatMap(jwt -> Requisicoes.idDoDocente(jwt).flatMap(docenteId -> {
            Map<String, Object> corpo = Requisicoes.copia(entrada);
            // Sempre o usuário do token (não aceita outro "cadastradoPor" vindo do front)
            corpo.put("cadastradoPorId", docenteId);
            corpo.put("cadastradoPorNome", jwt.getClaimAsString(Requisicoes.CLAIM_NOME));
            return servicos.encaminhar(HttpMethod.POST, Requisicoes.destino(MS_GRADE, request),
                    Requisicoes.token(request), corpo, MS_GRADE);
        }));
    }

    private Mono<ResponseEntity<byte[]>> repassar(HttpMethod metodo, ServerHttpRequest request) {
        return servicos.encaminhar(metodo, Requisicoes.destino(MS_GRADE, request), Requisicoes.token(request), null, MS_GRADE);
    }
}
