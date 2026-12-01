package com.arq_software_project.seguranca.dto;

import jakarta.validation.constraints.NotBlank;

// RF001: login com matrícula e senha (mesmo contrato do monólito / Auth.service.ts do front)
public record LoginRequest(

        @NotBlank(message = "A matrícula é obrigatória")
        String matricula,

        @NotBlank(message = "A senha é obrigatória")
        String senha
) {
}
