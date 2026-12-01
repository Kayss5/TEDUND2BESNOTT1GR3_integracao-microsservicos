package com.arq_software_project.seguranca.dto;

import com.arq_software_project.seguranca.entity.enums.Perfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

// Enviado pelo ms-docente ao editar um docente (PUT /internal/credenciais/{docenteId}).
// "senha" é opcional: vazia ou nula mantém a senha atual.
public record AtualizacaoCredencialRequest(

        @NotBlank(message = "A matrícula é obrigatória")
        @Size(max = 255)
        String matricula,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "E-mail inválido")
        @Size(max = 255)
        String email,

        @NotBlank(message = "O nome completo é obrigatório")
        @Size(max = 255)
        String nomeCompleto,

        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
        String senha,

        @NotEmpty(message = "Informe ao menos um perfil de acesso")
        Set<Perfil> perfis
) {
}
