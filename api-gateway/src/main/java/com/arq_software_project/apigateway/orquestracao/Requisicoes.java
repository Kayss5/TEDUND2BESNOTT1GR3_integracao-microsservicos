package com.arq_software_project.apigateway.orquestracao;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Utilitários comuns aos controllers de orquestração. */
final class Requisicoes {

    // Claims do JWT emitido pelo ms-seguranca
    static final String CLAIM_ID = "id";
    static final String CLAIM_NOME = "nome";
    static final String CLAIM_MATRICULA = "matricula";

    private Requisicoes() {
    }

    /** Cabeçalho Authorization da requisição do front (repassado aos serviços). */
    static String token(ServerHttpRequest request) {
        List<String> valores = request.getHeaders().get(HttpHeaders.AUTHORIZATION);
        return valores == null || valores.isEmpty() ? null : valores.get(0);
    }

    /** Mesmo caminho e query string da requisição do front, só que no serviço informado. */
    static URI destino(String servico, ServerHttpRequest request) {
        String consulta = request.getURI().getRawQuery();
        return URI.create("http://" + servico + request.getURI().getRawPath()
                + (consulta == null ? "" : "?" + consulta));
    }

    /** O JWT do usuário logado (401 se não houver). */
    static Mono<Jwt> usuarioLogado() {
        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .map(Authentication::getPrincipal)
                .filter(Jwt.class::isInstance)
                .cast(Jwt.class)
                .switchIfEmpty(Mono.error(new OrquestracaoException(HttpStatus.UNAUTHORIZED, "Não autenticado")));
    }

    /** Id do docente logado (claim "id"); 401 se o token não trouxer. */
    static Mono<Long> idDoDocente(Jwt jwt) {
        Long id = ServicosClient.paraLong(jwt.getClaim(CLAIM_ID));
        return id == null
                ? Mono.error(new OrquestracaoException(HttpStatus.UNAUTHORIZED, "O token não identifica o docente"))
                : Mono.just(id);
    }

    /** Cópia editável do corpo recebido (vazio se o front não mandou corpo). */
    static Map<String, Object> copia(Map<String, Object> entrada) {
        return entrada == null ? new LinkedHashMap<>() : new LinkedHashMap<>(entrada);
    }

    static boolean inativo(Map<String, Object> registro) {
        Object status = registro.get("status");
        return "INATIVO".equals(status) || "INATIVA".equals(status);
    }

    static String texto(Object valor) {
        return valor == null ? null : String.valueOf(valor).trim();
    }

    static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
