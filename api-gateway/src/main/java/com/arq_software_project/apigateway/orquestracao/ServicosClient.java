package com.arq_software_project.apigateway.orquestracao;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * Chamadas do gateway (orquestrador) aos microsserviços. Os endereços usam o nome do serviço no
 * Eureka (ex.: http://ms-docente/...), resolvido pelo load balancer. O token do usuário é repassado.
 */
@Component
public class ServicosClient {

    private static final ParameterizedTypeReference<Map<String, Object>> TIPO_OBJETO =
            new ParameterizedTypeReference<>() { };
    private static final ParameterizedTypeReference<List<Map<String, Object>>> TIPO_LISTA =
            new ParameterizedTypeReference<>() { };

    private final WebClient webClient;

    public ServicosClient(WebClient.Builder builder) {
        // clone(): o builder @LoadBalanced é compartilhado; não alterar o original.
        this.webClient = builder.clone().build();
    }

    /** Monta a URI com os parâmetros de consulta informados (ignora os nulos ou em branco). */
    public static URI uri(String url, Map<String, String> consulta) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(url);
        consulta.forEach((nome, valor) -> {
            if (valor != null && !valor.isBlank()) {
                builder.queryParam(nome, valor);
            }
        });
        return builder.build().encode().toUri();
    }

    public static URI uri(String url) {
        return uri(url, Map.of());
    }

    /** GET que devolve um objeto JSON. 404 vira "naoEncontrado" (404); falha do serviço vira 503. */
    public Mono<Map<String, Object>> buscarObjeto(URI uri, String autorizacao,
                                                  String servico, String naoEncontrado) {
        return ler(uri, autorizacao, TIPO_OBJETO, servico, naoEncontrado)
                .switchIfEmpty(Mono.error(new OrquestracaoException(HttpStatus.NOT_FOUND, naoEncontrado)));
    }

    /** GET que devolve uma lista JSON (vazia se o serviço responder sem corpo). */
    public Mono<List<Map<String, Object>>> buscarLista(URI uri, String autorizacao, String servico) {
        return ler(uri, autorizacao, TIPO_LISTA, servico, null)
                .defaultIfEmpty(List.of());
    }

    private <T> Mono<T> ler(URI uri, String autorizacao, ParameterizedTypeReference<T> tipo,
                            String servico, String naoEncontrado) {
        return webClient.get()
                .uri(uri)
                .headers(headers -> repassarToken(headers, autorizacao))
                .accept(MediaType.APPLICATION_JSON)
                .exchangeToMono(resposta -> {
                    HttpStatusCode status = resposta.statusCode();
                    if (status.is2xxSuccessful()) {
                        return resposta.bodyToMono(tipo);
                    }
                    return resposta.releaseBody()
                            .then(Mono.<T>error(traduzir(status, servico, naoEncontrado)));
                })
                .onErrorMap(WebClientRequestException.class, erro -> OrquestracaoException.indisponivel(servico));
    }

    private static OrquestracaoException traduzir(HttpStatusCode status, String servico, String naoEncontrado) {
        if (status.value() == 404 && naoEncontrado != null) {
            return new OrquestracaoException(HttpStatus.NOT_FOUND, naoEncontrado);
        }
        if (status.value() == 401 || status.value() == 403) {
            return new OrquestracaoException(status, "Acesso negado pelo serviço " + servico);
        }
        return OrquestracaoException.indisponivel(servico);
    }

    /**
     * Envia a requisição ao serviço e devolve a resposta dele sem alteração (status, tipo e corpo),
     * para que erros de validação (400/404/409) cheguem ao front exatamente como o serviço os gerou.
     */
    public Mono<ResponseEntity<byte[]>> encaminhar(HttpMethod metodo, URI uri, String autorizacao,
                                                   Object corpo, String servico) {
        WebClient.RequestBodySpec requisicao = webClient.method(metodo)
                .uri(uri)
                .headers(headers -> repassarToken(headers, autorizacao));
        WebClient.RequestHeadersSpec<?> pronta = corpo == null
                ? requisicao
                : requisicao.contentType(MediaType.APPLICATION_JSON).bodyValue(corpo);

        return pronta
                .exchangeToMono(resposta -> resposta.toEntity(byte[].class))
                .map(entidade -> {
                    ResponseEntity.BodyBuilder resposta = ResponseEntity.status(entidade.getStatusCode());
                    MediaType tipo = entidade.getHeaders().getContentType();
                    if (tipo != null) {
                        resposta = resposta.contentType(tipo);
                    }
                    byte[] conteudo = entidade.getBody() == null ? new byte[0] : entidade.getBody();
                    return resposta.body(conteudo);
                })
                .onErrorMap(WebClientRequestException.class, erro -> OrquestracaoException.indisponivel(servico));
    }

    private static void repassarToken(HttpHeaders headers, String autorizacao) {
        if (autorizacao != null) {
            headers.set(HttpHeaders.AUTHORIZATION, autorizacao);
        }
    }

    /** Converte número ou texto numérico em Long (null se ausente ou inválido). */
    public static Long paraLong(Object valor) {
        if (valor instanceof Number numero) {
            return numero.longValue();
        }
        if (valor instanceof String texto && !texto.isBlank()) {
            try {
                return Long.valueOf(texto.trim());
            } catch (NumberFormatException ignorado) {
                return null;
            }
        }
        return null;
    }
}
