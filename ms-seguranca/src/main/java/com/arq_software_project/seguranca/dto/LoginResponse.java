package com.arq_software_project.seguranca.dto;

import com.arq_software_project.seguranca.entity.enums.Perfil;

import java.util.Set;

// Mesmo formato da interface UsuarioAutenticado do front (Auth.service.ts)
public record LoginResponse(
        Long id,
        String matricula,
        String nomeCompleto,
        String email,
        Set<Perfil> perfis,
        String token) {
}
