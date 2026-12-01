package com.arq_software_project.docente.client;

import com.arq_software_project.docente.entity.enums.Perfil;

import java.util.Set;

// Contrato da API interna do ms-seguranca (/internal/credenciais)
public final class CredencialDtos {

    private CredencialDtos() {
    }

    public record NovaCredencial(Long docenteId, String matricula, String email, String nomeCompleto,
                                 String senha, Set<Perfil> perfis) {
    }

    // senha nula = mantém a atual
    public record AtualizacaoCredencial(String matricula, String email, String nomeCompleto,
                                        String senha, Set<Perfil> perfis) {
    }

    public record StatusCredencial(boolean ativo) {
    }

    public record Credencial(Long docenteId, String matricula, String email, String nomeCompleto,
                             Set<Perfil> perfis, boolean ativo) {
    }
}
