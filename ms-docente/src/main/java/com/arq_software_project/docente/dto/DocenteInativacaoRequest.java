package com.arq_software_project.docente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// RF006: motivo da inatividade (afastamento, desligamento, suspensão contratual etc.)
public record DocenteInativacaoRequest(

        @NotBlank(message = "O motivo da inatividade é obrigatório")
        @Size(max = 255)
        String motivoInatividade
) {
}
