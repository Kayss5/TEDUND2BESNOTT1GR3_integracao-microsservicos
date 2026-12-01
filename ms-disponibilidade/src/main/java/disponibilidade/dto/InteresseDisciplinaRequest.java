package disponibilidade.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InteresseDisciplinaRequest(
        @NotNull Long disciplinaId,
        @NotBlank @Size(max = 255) String disciplinaSigla,
        @NotBlank @Size(max = 255) String disciplinaDescricao,
        @NotNull @Min(1) @Max(5) Integer prioridade,
        @NotBlank @Size(max = 255) String semestre,
        @NotNull Long docenteId
) {
}
