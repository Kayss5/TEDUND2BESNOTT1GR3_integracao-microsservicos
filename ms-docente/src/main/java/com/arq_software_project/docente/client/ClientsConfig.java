package com.arq_software_project.docente.client;

import com.arq_software_project.docente.security.ChaveInternaFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.net.http.HttpClient;
import java.time.Duration;

// Comunicação síncrona entre microsserviços: RestClient + interfaces @HttpExchange (sem Spring Cloud)
@Configuration
public class ClientsConfig {

    private static final Duration TEMPO_CONEXAO = Duration.ofSeconds(2);
    private static final Duration TEMPO_RESPOSTA = Duration.ofSeconds(5);

    @Bean
    public SegurancaClient segurancaClient(@Value("${app.clients.seguranca-url}") String url,
                                           @Value("${app.interno.chave}") String chaveInterna) {
        RestClient restClient = RestClient.builder()
                .baseUrl(url)
                .requestFactory(fabrica())
                .defaultHeader(ChaveInternaFilter.CABECALHO, chaveInterna)
                .build();
        return criar(restClient, SegurancaClient.class);
    }

    // Repassa o token de quem chamou o ms-docente (o outro serviço também exige JWT)
    static RestClient restClientComTokenDoUsuario(String url) {
        return RestClient.builder()
                .baseUrl(url)
                .requestFactory(fabrica())
                .requestInterceptor(propagarToken())
                .build();
    }

    static <T> T criar(RestClient restClient, Class<T> tipo) {
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build().createClient(tipo);
    }

    // Cliente HTTP do JDK: aceita PATCH e tem timeouts (sem timeout, um serviço travado trava o outro)
    private static JdkClientHttpRequestFactory fabrica() {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(TEMPO_CONEXAO).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(httpClient);
        fabrica.setReadTimeout(TEMPO_RESPOSTA);
        return fabrica;
    }

    private static ClientHttpRequestInterceptor propagarToken() {
        return (request, body, execution) -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
                String autorizacao = atributos.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (autorizacao != null) {
                    request.getHeaders().set(HttpHeaders.AUTHORIZATION, autorizacao);
                }
            }
            return execution.execute(request, body);
        };
    }
}
