package com.arq_software_project.apigateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Registra no ms-auditoria as operações de escrita (POST, PUT, PATCH e DELETE) feitas por
 * usuários autenticados. É um WebFilter (e não um GlobalFilter) para auditar também as rotas
 * orquestradas pelo próprio gateway (mapa-final), que não passam pelo pipeline de rotas.
 * Se a auditoria estiver fora do ar, a resposta da operação principal não é afetada.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE) // depois da segurança, para o usuário já estar autenticado
public class AuditoriaWebFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaWebFilter.class);
    private static final Set<HttpMethod> METODOS_AUDITADOS =
            Set.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE);
    private static final Pattern ID_NO_CAMINHO = Pattern.compile("(?:^|/)(\\d+)(?:/|$)");

    private final WebClient webClient;

    public AuditoriaWebFilter(WebClient.Builder builder) {
        // clone(): o builder @LoadBalanced é compartilhado; não alterar o original.
        this.webClient = builder.clone().baseUrl("http://ms-auditoria").build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        HttpMethod metodo = exchange.getRequest().getMethod();
        String caminho = exchange.getRequest().getURI().getRawPath();

        if (!deveAuditar(metodo, caminho)) {
            return chain.filter(exchange);
        }

        String bearer = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        return chain.filter(exchange).then(Mono.defer(() ->
                ReactiveSecurityContextHolder.getContext()
                        .map(SecurityContext::getAuthentication)
                        .filter(Authentication::isAuthenticated)
                        .flatMap(auth -> enviar(auth, metodo, caminho, statusDe(exchange), bearer))
                        .timeout(Duration.ofSeconds(3))
                        .onErrorResume(erro -> {
                            log.warn("Falha ao enviar evento para ms-auditoria: {}", erro.getMessage());
                            return Mono.empty();
                        })
                        .then()));
    }

    private static boolean deveAuditar(HttpMethod metodo, String caminho) {
        return metodo != null
                && METODOS_AUDITADOS.contains(metodo)
                && !caminho.startsWith("/api/auth/")
                && !caminho.startsWith("/api/auditoria");
    }

    private static int statusDe(ServerWebExchange exchange) {
        HttpStatusCode status = exchange.getResponse().getStatusCode();
        return status == null ? 200 : status.value();
    }

    private Mono<Void> enviar(Authentication auth, HttpMethod metodo, String caminho, int status, String bearer) {
        String perfis = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(a -> a.replaceFirst("^ROLE_", ""))
                .sorted()
                .collect(Collectors.joining(","));

        String[] partes = caminho.replaceFirst("^/api/", "").split("/");
        String recurso = partes.length == 0 ? "" : partes[0];

        Map<String, Object> evento = new LinkedHashMap<>();
        evento.put("usuario", auth.getName());
        evento.put("perfis", perfis);
        evento.put("acao", acaoDe(metodo, caminho));
        evento.put("recurso", recurso);
        evento.put("metodo", metodo.name());
        evento.put("caminho", caminho);
        evento.put("statusHttp", status);
        evento.put("sucesso", status < 400);

        Matcher matcher = ID_NO_CAMINHO.matcher(caminho);
        if (matcher.find()) {
            try {
                evento.put("registroId", Long.valueOf(matcher.group(1)));
            } catch (NumberFormatException ignorado) {
                // id grande demais: registra sem registroId
            }
        }

        return webClient.post()
                .uri("/auditorias")
                .headers(headers -> {
                    if (bearer != null) {
                        headers.set(HttpHeaders.AUTHORIZATION, bearer);
                    }
                })
                .bodyValue(evento)
                .retrieve()
                .toBodilessEntity()
                .then();
    }

    private static String acaoDe(HttpMethod metodo, String caminho) {
        if (HttpMethod.POST.equals(metodo)) {
            return "CADASTRO";
        }
        if (HttpMethod.PUT.equals(metodo)) {
            return "EDICAO";
        }
        if (HttpMethod.PATCH.equals(metodo)) {
            if (caminho.endsWith("/inativar")) {
                return "INATIVACAO";
            }
            if (caminho.endsWith("/ativar")) {
                return "ATIVACAO";
            }
        }
        return "OUTRA";
    }
}
