package com.arq_software_project.seguranca.exception;

// Login recusado: responde 401
public class CredenciaisInvalidasException extends RuntimeException {
    public CredenciaisInvalidasException(String message) {
        super(message);
    }
}
