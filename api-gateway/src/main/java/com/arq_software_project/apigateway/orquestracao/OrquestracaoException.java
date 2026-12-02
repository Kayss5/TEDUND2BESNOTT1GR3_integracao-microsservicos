package com.arq_software_project.apigateway.orquestracao;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import java.util.Map;

/** Erro de uma orquestração do gateway; vira um ProblemDetail (mesmo padrão dos microsserviços). */
public class OrquestracaoException extends RuntimeException {

    private final HttpStatusCode status;
    private final Map<String, String> erros;

    public OrquestracaoException(HttpStatusCode status, String mensagem) {
        this(status, mensagem, Map.of());
    }

    public OrquestracaoException(HttpStatusCode status, String mensagem, Map<String, String> erros) {
        super(mensagem);
        this.status = status;
        this.erros = erros;
    }

    public static OrquestracaoException indisponivel(String servico) {
        return new OrquestracaoException(HttpStatus.SERVICE_UNAVAILABLE,
                "O serviço " + servico + " está indisponível no momento");
    }

    public HttpStatusCode getStatus() {
        return status;
    }

    public Map<String, String> getErros() {
        return erros;
    }
}
