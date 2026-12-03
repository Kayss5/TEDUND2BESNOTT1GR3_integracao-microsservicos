package ucsal.ms_curso.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

// Mesmo contrato do DisciplinaRequest do monolito
public record DisciplinaRequest(

        @NotBlank(message = "A sigla é obrigatória")
        @Size(max = 255)
        String sigla,

        @NotBlank(message = "A descrição é obrigatória")
        @Size(max = 255)
        String descricao,

        @NotNull(message = "A carga horária é obrigatória")
        @Positive(message = "A carga horária deve ser maior que zero")
        Integer cargaHoraria,

        // RN006: vinculada obrigatoriamente a um unico Curso
        @NotNull(message = "O Curso é obrigatório")
        Long cursoId
) {
}
