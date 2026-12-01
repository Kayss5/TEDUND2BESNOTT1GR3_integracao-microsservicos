package com.arq_software_project.seguranca.dto;

import com.arq_software_project.seguranca.entity.Credencial;
import com.arq_software_project.seguranca.entity.enums.Perfil;

import java.util.Set;

// Nunca expõe o hash da senha
public record CredencialResponse(
        Long docenteId,
        String matricula,
        String email,
        String nomeCompleto,
        Set<Perfil> perfis,
        boolean ativo) {

    public static CredencialResponse from(Credencial credencial) {
        return new CredencialResponse(
                credencial.getDocenteId(),
                credencial.getMatricula(),
                credencial.getEmail(),
                credencial.getNomeCompleto(),
                Set.copyOf(credencial.getPerfis()),
                credencial.isAtivo());
    }
}
