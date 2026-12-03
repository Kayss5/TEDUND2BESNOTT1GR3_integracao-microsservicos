package ucsal.ms_curso.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Mesmos campos da entidade Curso do monolito, exceto o vinculo com o Centro Academico
@Getter
@Setter
@Entity
@Table(name = "curso")
public class Curso extends EntidadeBase {

    private String sigla;
    private String descricao;

    // Turnos como texto ("MATUTINO,NOTURNO"), igual ao monolito
    private String turnos;

    private String coordenador;

    // O Centro Academico mora no ms-instituicao. Regra do grupo: sem FK entre servicos
    // e sem chamadas entre microsservicos. Guardamos so o id e uma copia do nome,
    // que o API gateway valida e preenche antes de chamar este servico.
    @Column(name = "centro_academico_id", nullable = false)
    private Long centroAcademicoId;

    @Column(name = "centro_academico_nome")
    private String centroAcademicoNome;
}
