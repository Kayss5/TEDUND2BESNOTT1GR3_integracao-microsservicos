package com.arq_software_project.auditoria_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;

public record AuditoriaRequest(
        @NotBlank @Size(max = 255) String usuario,
        @Size(max = 255) String perfis,
        @NotNull AcaoAuditoria acao,
        @NotBlank @Size(max = 100) String recurso,
        Long registroId,
        @NotBlank @Size(max = 10) String metodo,
        @NotBlank @Size(max = 500) String caminho,
        @NotNull @Min(100) @Max(599) Integer statusHttp,
        @NotNull Boolean sucesso
) {
}
