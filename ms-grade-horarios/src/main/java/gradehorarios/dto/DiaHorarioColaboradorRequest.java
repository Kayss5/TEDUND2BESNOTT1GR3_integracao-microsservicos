package gradehorarios.dto;

import gradehorarios.enums.DiaSemana;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record DiaHorarioColaboradorRequest(
        @NotNull(message = "O dia é obrigatório")
        DiaSemana dia,

        @NotNull(message = "O horário de início é obrigatório")
        LocalTime horarioInicio,

        @NotNull(message = "O horário de fim é obrigatório")
        LocalTime horarioFim,

        @NotBlank(message = "O semestre é obrigatório")
        @Size(max = 255)
        String semestre,

        @NotNull(message = "O colaborador é obrigatório")
        Long cadastradoPorId,

        @NotBlank(message = "O nome do colaborador é obrigatório")
        @Size(max = 255)
        String cadastradoPorNome
) {
    @AssertTrue(message = "Os horários devem ser informados sem frações de segundo")
    public boolean isHorariosSemFracoesDeSegundo() {
        return (horarioInicio == null || horarioInicio.getNano() == 0)
                && (horarioFim == null || horarioFim.getNano() == 0);
    }
}
