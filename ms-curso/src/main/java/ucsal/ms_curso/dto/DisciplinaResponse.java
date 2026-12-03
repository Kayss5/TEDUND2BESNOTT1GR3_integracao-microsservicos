package ucsal.ms_curso.dto;

import ucsal.ms_curso.model.entity.Disciplina;
import ucsal.ms_curso.model.entity.Status;

import java.time.LocalDateTime;

// Mesmo contrato do DisciplinaResponse do monolito
public record DisciplinaResponse(
        Long id,
        String sigla,
        String descricao,
        Integer cargaHoraria,
        Long cursoId,
        String cursoSigla,
        Status status,
        LocalDateTime dataCadastramento
) {

    public static DisciplinaResponse from(Disciplina disciplina) {
        return new DisciplinaResponse(
                disciplina.getId(),
                disciplina.getSigla(),
                disciplina.getDescricao(),
                disciplina.getCargaHoraria(),
                disciplina.getCurso().getId(),
                disciplina.getCurso().getSigla(),
                disciplina.getStatus(),
                disciplina.getDataCadastramento()
        );
    }
}
