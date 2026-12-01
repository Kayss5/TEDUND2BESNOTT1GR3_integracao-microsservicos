package ucsal.ms_curso.dto;

import ucsal.ms_curso.model.entity.Disciplina;

public record DisciplinaDTO(Long id, String nome, Integer cargaHoraria, Long cursoId) {

    public static DisciplinaDTO fromEntity(Disciplina d) {
        return new DisciplinaDTO(d.getId(), d.getNome(), d.getCargaHoraria(), d.getCurso().getId());
    }
}
