package com.arq_software_project.apigateway.filter;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class AuditoriaGlobalFilter implements GlobalFilter, Ordered {

    private static final Pattern ID_NO_CAMINHO = Pattern.compile("(?:^|/)(\\d+)(?:/|$)");
    private final WebClient webClient;

    public AuditoriaGlobalFilter(WebClient.Builder builder) {
        this.webClient = builder.baseUrl("http://ms-auditoria").build();
    }

    @Override public int getOrder() { return Ordered.LOWEST_PRECEDENCE; }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        HttpMethod method = exchange.getRequest().getMethod();
        String path = exchange.getRequest().getURI().getRawPath();

        if (method == null || !List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE).contains(method)
                || path.startsWith("/api/auth/") || path.startsWith("/api/auditoria")) {
            return chain.filter(exchange);
        }

        return exchange.getPrincipal().cast(Authentication.class).map(Optional::of).defaultIfEmpty(Optional.empty())
            .flatMap(optionalAuth -> {
                if (optionalAuth.isEmpty()) return chain.filter(exchange);
                Authentication auth = optionalAuth.get();
                String bearer = exchange.getRequest().getHeaders().getFirst("Authorization");
                return chain.filter(exchange).then(Mono.defer(() -> {
                    int status = exchange.getResponse().getStatusCode() == null ? 200 : exchange.getResponse().getStatusCode().value();
                    String perfis = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                        .map(a -> a.replaceFirst("^ROLE_", "")).sorted().collect(Collectors.joining(","));
                    String[] partes = path.replaceFirst("^/api/", "").split("/");
                    String recurso = partes.length == 0 ? "" : partes[0];
                    Map<String,Object> evento = new java.util.HashMap<>();
                    evento.put("usuario", auth.getName()); evento.put("perfis", perfis);
                    evento.put("acao", switch (method.name()) {
                        case "POST" -> "CADASTRO"; case "PUT" -> "EDICAO";
                        case "PATCH" -> path.endsWith("/inativar") ? "INATIVACAO" : path.endsWith("/ativar") ? "ATIVACAO" : "OUTRA";
                        default -> "OUTRA";
                    });
                    evento.put("recurso", recurso); evento.put("metodo", method.name());
                    evento.put("caminho", path); evento.put("statusHttp", status); evento.put("sucesso", status < 400);
                    Matcher matcher = ID_NO_CAMINHO.matcher(path);
                    if (matcher.find()) { try { evento.put("registroId", Long.valueOf(matcher.group(1))); } catch (NumberFormatException ignored) { } }
                    return webClient.post().uri("/auditorias").headers(headers -> { if (bearer != null) headers.set("Authorization", bearer); })
                        .bodyValue(evento).retrieve().toBodilessEntity()
                        .doOnError(erro -> org.slf4j.LoggerFactory.getLogger(AuditoriaGlobalFilter.class)
                            .warn("Falha ao enviar evento para ms-auditoria: {}", erro.getMessage()))
                        .onErrorResume(erro -> Mono.empty()).then();
                }));
            });
    }
}
