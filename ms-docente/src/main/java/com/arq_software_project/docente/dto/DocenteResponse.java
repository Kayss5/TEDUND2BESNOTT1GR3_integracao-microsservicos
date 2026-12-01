package com.arq_software_project.docente.dto;

import com.arq_software_project.docente.entity.Docente;
import com.arq_software_project.docente.entity.enums.Perfil;
import com.arq_software_project.docente.entity.enums.StatusCadastro;

import java.time.LocalDateTime;
import java.util.Set;

// Mesmo JSON do monólito (o front Angular não muda)
public record DocenteResponse(
        Long id,
        String matricula,
        String nomeCompleto,
        String email,
        String telefone,
        Set<Perfil> perfis,
        Long centroAcademicoId,
        String centroAcademicoNome,
        StatusCadastro status,
        String motivoInatividade,
        LocalDateTime dataCadastramento
) {

    public static DocenteResponse from(Docente docente) {
        return new DocenteResponse(
                docente.getId(),
                docente.getMatricula(),
                docente.getNomeCompleto(),
                docente.getEmail(),
                docente.getTelefone(),
                Set.copyOf(docente.getPerfis()),
                docente.getCentroAcademicoId(),
                docente.getCentroAcademicoNome(),
                docente.getStatus(),
                docente.getMotivoInatividade(),
                docente.getDataCadastramento()
        );
    }
}
