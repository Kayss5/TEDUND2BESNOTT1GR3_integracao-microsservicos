package com.arq_software_project.docente.dto;

import com.arq_software_project.docente.entity.Docente;
import com.arq_software_project.docente.entity.enums.StatusCadastro;

// Para os outros microsserviços (disponibilidade, interesses, mapa final, relatórios):
// mostrar o nome do docente e checar se está ATIVO, sem expor e-mail e telefone.
public record DocenteResumoResponse(
        Long id,
        String matricula,
        String nomeCompleto,
        Long centroAcademicoId,
        StatusCadastro status) {

    public static DocenteResumoResponse from(Docente docente) {
        return new DocenteResumoResponse(
                docente.getId(),
                docente.getMatricula(),
                docente.getNomeCompleto(),
                docente.getCentroAcademicoId(),
                docente.getStatus());
    }
}
