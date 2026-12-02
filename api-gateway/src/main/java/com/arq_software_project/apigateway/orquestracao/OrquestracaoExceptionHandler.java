package com.arq_software_project.apigateway.orquestracao;

import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class OrquestracaoExceptionHandler {

    @ExceptionHandler(OrquestracaoException.class)
    public ResponseEntity<ProblemDetail> tratar(OrquestracaoException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
        if (!ex.getErros().isEmpty()) {
            problema.setProperty("erros", ex.getErros());
        }
        return ResponseEntity.status(ex.getStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }
}
