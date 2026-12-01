package gradehorarios.dto;

import gradehorarios.entity.DiaHorarioColaborador;
import gradehorarios.enums.DiaSemana;
import gradehorarios.enums.Status;

import java.time.LocalDateTime;
import java.time.LocalTime;

public record DiaHorarioColaboradorResponse(
        Long id,
        DiaSemana dia,
        LocalTime horarioInicio,
        LocalTime horarioFim,
        String semestre,
        Status status,
        Long cadastradoPorId,
        String cadastradoPorNome,
        LocalDateTime dataCadastramento
) {

    public static DiaHorarioColaboradorResponse from(DiaHorarioColaborador horario) {
        return new DiaHorarioColaboradorResponse(
                horario.getId(),
                horario.getDia(),
                horario.getHorarioInicio(),
                horario.getHorarioFim(),
                horario.getSemestre(),
                horario.getStatus(),
                horario.getCadastradoPorId(),
                horario.getCadastradoPorNome(),
                horario.getDataCadastramento());
    }
}
