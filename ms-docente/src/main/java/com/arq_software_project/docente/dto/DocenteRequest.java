package com.arq_software_project.docente.dto;

import com.arq_software_project.docente.entity.enums.Perfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record DocenteRequest(

        @NotBlank(message = "A matrícula é obrigatória")
        @Size(max = 255)
        String matricula,

        @NotBlank(message = "O nome completo é obrigatório")
        @Size(max = 255)
        String nomeCompleto,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "E-mail inválido")
        @Size(max = 255)
        String email,

        @Size(max = 255)
        String telefone,

        // Não é gravada aqui: é repassada ao ms-seguranca, que guarda só o hash BCrypt
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
        String senha,

        // RN009: o docente pode acumular outros perfis além de COLABORADOR
        Set<Perfil> perfis,

        // RN005: vinculado obrigatoriamente a um único CA
        @NotNull(message = "O Centro Acadêmico é obrigatório")
        Long centroAcademicoId,

        // Preenchido pelo API Gateway (orquestrador) depois de validar o CA no ms-instituicao.
        // Usado quando a validação direta está desligada (ESTRUTURA_URL vazio).
        @Size(max = 255)
        String centroAcademicoNome
) {
}
