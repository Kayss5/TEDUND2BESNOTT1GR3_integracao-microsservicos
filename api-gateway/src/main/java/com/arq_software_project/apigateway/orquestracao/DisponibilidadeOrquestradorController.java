package com.arq_software_project.apigateway.orquestracao;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Disponibilidade do docente (RF016). O front manda só { dia, horarioInicio, horarioFim, semestre }
 * e lista "as minhas" em /minhas, como no monólito (que usava o usuário logado). O ms-disponibilidade
 * não chama ninguém: o gateway informa o docente (claims do token) e a grade ativa do colaborador
 * para aquele dia e semestre (ms-grade-horarios), que ele usa para conferir se o horário cabe na grade.
 */
@RestController
@RequestMapping("/api/horarios-usuario")
public class DisponibilidadeOrquestradorController {

    private static final String MS_DISPONIBILIDADE = "ms-disponibilidade";
    private static final String MS_GRADE = "ms-grade-horarios";

    private final ServicosClient servicos;

    public DisponibilidadeOrquestradorController(ServicosClient servicos) {
        this.servicos = servicos;
    }

    // ---------------------------------------------------------------- repasse direto

    /** Todas as disponibilidades (colaborador / administrador, usado no Mapa Final). */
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

    /** Disponibilidades do docente logado no semestre (o ms-disponibilidade filtra por docenteId). */
    @GetMapping("/minhas")
    public Mono<ResponseEntity<byte[]>> minhas(@RequestParam(required = false) String semestre,
                                               ServerHttpRequest request) {
        return Requisicoes.usuarioLogado().flatMap(Requisicoes::idDoDocente).flatMap(docenteId -> {
            URI uri = ServicosClient.uri("http://" + MS_DISPONIBILIDADE + "/api/horarios-usuario",
                    Map.of("docenteId", String.valueOf(docenteId), "semestre", semestre == null ? "" : semestre));
            return servicos.encaminhar(HttpMethod.GET, uri, Requisicoes.token(request), null, MS_DISPONIBILIDADE);
        });
    }

    @PostMapping
    public Mono<ResponseEntity<byte[]>> cadastrar(@RequestBody(required = false) Map<String, Object> entrada,
                                                  ServerHttpRequest request) {
        String token = Requisicoes.token(request);
        return Requisicoes.usuarioLogado().flatMap(jwt -> Requisicoes.idDoDocente(jwt).flatMap(docenteId -> {
            Map<String, Object> corpo = Requisicoes.copia(entrada);
            corpo.put("docenteId", docenteId);
            corpo.put("docenteNome", jwt.getClaimAsString(Requisicoes.CLAIM_NOME));
            corpo.put("docenteMatricula", jwt.getClaimAsString(Requisicoes.CLAIM_MATRICULA));
            return gradeAtiva(corpo, token).flatMap(grade -> {
                corpo.put("gradeAtiva", grade);
                return servicos.encaminhar(HttpMethod.POST, Requisicoes.destino(MS_DISPONIBILIDADE, request),
                        token, corpo, MS_DISPONIBILIDADE);
            });
        }));
    }

    /**
     * Horários ATIVOS da grade do colaborador no mesmo dia e semestre. Sem dia ou semestre no corpo,
     * devolve lista vazia e o ms-disponibilidade responde 400 apontando os campos que faltam.
     */
    private Mono<List<Map<String, Object>>> gradeAtiva(Map<String, Object> corpo, String token) {
        String semestre = Requisicoes.texto(corpo.get("semestre"));
        String dia = Requisicoes.texto(corpo.get("dia"));
        if (Requisicoes.vazio(semestre) || Requisicoes.vazio(dia)) {
            return Mono.just(List.of());
        }
        URI uri = ServicosClient.uri("http://" + MS_GRADE + "/api/horarios-colaborador",
                Map.of("semestre", semestre, "dia", dia, "status", "ATIVO"));
        return servicos.buscarLista(uri, token, MS_GRADE)
                .map(itens -> itens.stream().map(DisponibilidadeOrquestradorController::itemDaGrade).toList());
    }

    // Só os campos que o ms-disponibilidade espera em GradeAtivaItem
    private static Map<String, Object> itemDaGrade(Map<String, Object> horario) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("dia", horario.get("dia"));
        item.put("horarioInicio", horario.get("horarioInicio"));
        item.put("horarioFim", horario.get("horarioFim"));
        item.put("semestre", horario.get("semestre"));
        item.put("status", horario.get("status"));
        return item;
    }

    private Mono<ResponseEntity<byte[]>> repassar(HttpMethod metodo, ServerHttpRequest request) {
        return servicos.encaminhar(metodo, Requisicoes.destino(MS_DISPONIBILIDADE, request),
                Requisicoes.token(request), null, MS_DISPONIBILIDADE);
    }
}
