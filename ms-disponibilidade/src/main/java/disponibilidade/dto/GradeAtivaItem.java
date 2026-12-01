package disponibilidade.dto;

import disponibilidade.enums.DiaSemana;
import disponibilidade.enums.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record GradeAtivaItem(
        @NotNull DiaSemana dia,
        @NotNull LocalTime horarioInicio,
        @NotNull LocalTime horarioFim,
        @NotBlank @Size(max = 255) String semestre,
        @NotNull Status status
) {
}
