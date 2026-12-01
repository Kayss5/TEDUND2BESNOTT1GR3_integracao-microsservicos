package disponibilidade.dto;

import disponibilidade.enums.DiaSemana;
import disponibilidade.enums.Status;

import java.time.LocalDateTime;
import java.time.LocalTime;

public record DisponibilidadeResponse(
        Long id,
        DiaSemana dia,
        LocalTime horarioInicio,
        LocalTime horarioFim,
        String semestre,
        Status status,
        Long docenteId,
        String docenteNome,
        String docenteMatricula,
        LocalDateTime dataCadastramento
) {
}
