package disponibilidade.dto;

import disponibilidade.enums.DiaSemana;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;
import java.util.List;

public record DisponibilidadeRequest(
        @NotNull DiaSemana dia,
        @NotNull LocalTime horarioInicio,
        @NotNull LocalTime horarioFim,
        @NotBlank @Size(max = 255) String semestre,
        @NotNull Long docenteId,
        @NotBlank @Size(max = 255) String docenteNome,
        @NotBlank @Size(max = 255) String docenteMatricula,
        @NotNull @Valid List<@NotNull GradeAtivaItem> gradeAtiva
) {
}
