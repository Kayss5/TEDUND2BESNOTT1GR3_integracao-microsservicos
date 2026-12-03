package ucsal.ms_instituicao.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Mesmo contrato do IesRequest do monolito
public record IesRequest(
        @NotBlank(message = "A sigla não pode estar em branco")
        String sigla,
        @NotBlank(message = "O nome não pode estar em branco")
        String nome,
        @Email
        @NotBlank(message = "O email não pode estar em branco")
        String emailCentral,
        @NotBlank(message = "O telefone não pode estar em branco")
        String telefoneCentral,
        @NotBlank(message = "O nome do reitor não pode estar em branco")
        String nomeReitor,
        // RF002: pro-reitorias e nomeacoes (texto livre, uma por linha)
        @Size(max = 1000, message = "As pró-reitorias devem ter no máximo 1000 caracteres")
        String proReitorias) {
}
