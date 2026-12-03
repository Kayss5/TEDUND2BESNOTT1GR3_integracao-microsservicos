package ucsal.ms_instituicao.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Mesmos campos da entidade CentroAcademico do monolito
@Getter
@Setter
@Entity
@Table(name = "centro_academico")
public class CentroAcademico extends EntidadeBase {

    private String nome;
    private String emailCentral;
    private String telefoneCentral;
    private String coordenador;

    // IES 1 --possui--> 0..* CentroAcademico (mesmo servico, entao FK real)
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "ies_id", nullable = false)
    private Ies ies;
}
