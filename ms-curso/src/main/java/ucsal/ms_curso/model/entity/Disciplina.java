package ucsal.ms_curso.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Mesmos campos da entidade Disciplina do monolito
@Getter
@Setter
@Entity
@Table(name = "disciplina")
public class Disciplina extends EntidadeBase {

    private String sigla;
    private String descricao;
    private Integer cargaHoraria;

    // Curso 1 --oferece--> 0..* Disciplina (mesmo servico, entao FK real)
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "curso_id", nullable = false)
    private Curso curso;
}
