package ucsal.ms_curso.dto;

import ucsal.ms_curso.model.entity.Curso;

import java.util.List;

public record CursoDTO(Long id, String nome, String descricao, Integer cargaHoraria,
                       List<DisciplinaDTO> disciplinas) {

    public static CursoDTO fromEntity(Curso c) {
        List<DisciplinaDTO> lista = c.getDisciplinas().stream().map(DisciplinaDTO::fromEntity).toList();
        return new CursoDTO(c.getId(), c.getNome(), c.getDescricao(), c.getCargaHoraria(), lista);
    }
}
