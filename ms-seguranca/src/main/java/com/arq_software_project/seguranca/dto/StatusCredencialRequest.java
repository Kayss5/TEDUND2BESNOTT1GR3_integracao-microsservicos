package com.arq_software_project.seguranca.dto;

import jakarta.validation.constraints.NotNull;

// RF006: o ms-docente bloqueia (false) ou libera (true) o login ao inativar/ativar o docente
public record StatusCredencialRequest(

        @NotNull(message = "Informe se a credencial está ativa")
        Boolean ativo
) {
}
