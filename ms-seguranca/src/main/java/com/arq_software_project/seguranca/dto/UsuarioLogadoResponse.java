package com.arq_software_project.seguranca.dto;

import com.arq_software_project.seguranca.entity.enums.Perfil;

import java.util.Set;

public record UsuarioLogadoResponse(
        Long id,
        String nomeCompleto,
        String email,
        Set<Perfil> perfis) {
}
