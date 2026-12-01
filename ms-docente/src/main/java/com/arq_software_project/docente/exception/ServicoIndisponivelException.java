package com.arq_software_project.docente.exception;

// Outro microsserviço necessário para concluir a operação não respondeu: responde 503
public class ServicoIndisponivelException extends RuntimeException {
    public ServicoIndisponivelException(String message, Throwable cause) {
        super(message, cause);
    }
}
