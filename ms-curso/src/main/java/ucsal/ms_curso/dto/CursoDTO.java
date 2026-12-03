package ucsal.ms_curso.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.NoArgsConstructor;
import ucsal.ms_curso.model.entity.Curso;
import ucsal.ms_curso.model.entity.Status;

import java.util.List;

@Data
@NoArgsConstructor
public class CursoDTO {

    private Long id;

    @NotBlank(message = "O nome e obrigatorio")
    private String nome;

    private String descricao;

    @Positive(message = "A carga horaria deve ser maior que zero")
    private Integer cargaHoraria;

    // Preenchidos so na resposta
    private Status status;
    private List<DisciplinaDTO> disciplinas;

    public CursoDTO(Curso curso) {
        this.id = curso.getId();
        this.nome = curso.getNome();
        this.descricao = curso.getDescricao();
        this.cargaHoraria = curso.getCargaHoraria();
        this.status = curso.getStatus();
        this.disciplinas = curso.getDisciplinas().stream()
                .map(DisciplinaDTO::new)
                .toList();
    }
}
