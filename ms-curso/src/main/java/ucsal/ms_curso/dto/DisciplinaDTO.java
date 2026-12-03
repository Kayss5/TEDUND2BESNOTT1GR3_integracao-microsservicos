package ucsal.ms_curso.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.NoArgsConstructor;
import ucsal.ms_curso.model.entity.Disciplina;
import ucsal.ms_curso.model.entity.Status;

@Data
@NoArgsConstructor
public class DisciplinaDTO {

    private Long id;

    @NotBlank(message = "O nome e obrigatorio")
    private String nome;

    @Positive(message = "A carga horaria deve ser maior que zero")
    private Integer cargaHoraria;

    @NotNull(message = "O cursoId e obrigatorio")
    private Long cursoId;

    // Preenchidos so na resposta
    private String cursoNome;
    private Status status;

    public DisciplinaDTO(Disciplina disciplina) {
        this.id = disciplina.getId();
        this.nome = disciplina.getNome();
        this.cargaHoraria = disciplina.getCargaHoraria();
        this.cursoId = disciplina.getCurso().getId();
        this.cursoNome = disciplina.getCurso().getNome();
        this.status = disciplina.getStatus();
    }
}
