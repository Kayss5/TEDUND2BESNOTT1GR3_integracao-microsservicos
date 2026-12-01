package ucsal.ms_mapa_final.dto;

import ucsal.ms_mapa_final.model.entity.MapaFinal;
import ucsal.ms_mapa_final.model.entity.enums.DiaSemana;
import ucsal.ms_mapa_final.model.entity.enums.StatusCadastro;

import java.time.LocalDate;
import java.time.LocalTime;

// Mesmo formato do monólito: o front Angular não muda
public record MapaFinalResponse(
        Long id,
        String semestre,
        DiaSemana dia,
        LocalTime horarioInicio,
        LocalTime horarioFim,
        // O front identifica e edita o horário do vínculo por este id
        Long diaHorarioUsuarioId,
        Long docenteId,
        String docenteNome,
        String matricula,
        Long disciplinaId,
        String disciplinaSigla,
        String disciplinaDescricao,
        StatusCadastro status,
        LocalDate dataGeracao
) {

    public static MapaFinalResponse from(MapaFinal mapa) {
        return new MapaFinalResponse(
                mapa.getId(),
                mapa.getSemestre(),
                mapa.getDia(),
                mapa.getHorarioInicio(),
                mapa.getHorarioFim(),
                mapa.getDiaHorarioUsuarioId(),
                mapa.getDocenteId(),
                mapa.getDocenteNome(),
                mapa.getMatricula(),
                mapa.getDisciplinaId(),
                mapa.getDisciplinaSigla(),
                mapa.getDisciplinaDescricao(),
                mapa.getStatus(),
                mapa.getDataGeracao());
    }
}
