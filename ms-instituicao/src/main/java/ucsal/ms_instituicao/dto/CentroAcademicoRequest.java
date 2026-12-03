package ucsal.ms_instituicao.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Mesmo contrato do CentroAcademicoRequest do monolito
public record CentroAcademicoRequest(

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 255)
        String nome,

        @Email(message = "E-mail inválido")
        @Size(max = 255)
        String emailCentral,

        @Size(max = 255)
        String telefoneCentral,

        // RN002: um unico coordenador por CA
        @NotBlank(message = "O coordenador é obrigatório")
        @Size(max = 255)
        String coordenador,

        // RN003: vinculado obrigatoriamente a uma unica IES
        @NotNull(message = "A IES é obrigatória")
        Long iesId
) {
}
