package ucsal.ms_curso.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

// @Getter/@Setter em vez de @Data: evita toString/equals/hashCode em loop (Curso -> Disciplinas -> Curso ...)
@Getter
@Setter
@Entity
@Table(name = "curso")
public class Curso extends EntidadeBase {

    @Column(nullable = false)
    private String nome;

    private String descricao;
    private Integer cargaHoraria;

    // Um curso possui varias disciplinas (1:N).
    // Sem cascade: inativar o curso nao mexe nas disciplinas, que podem estar em uso em outros servicos.
    @OneToMany(mappedBy = "curso")
    private List<Disciplina> disciplinas = new ArrayList<>();
}
