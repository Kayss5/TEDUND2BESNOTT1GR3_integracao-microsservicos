package ucsal.ms_curso.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "disciplina")
public class Disciplina extends EntidadeBase {

    @Column(nullable = false)
    private String nome;

    private Integer cargaHoraria;

    // Varias disciplinas pertencem a um curso (N:1)
    @ManyToOne
    @JoinColumn(name = "curso_id", nullable = false)
    private Curso curso;
}
