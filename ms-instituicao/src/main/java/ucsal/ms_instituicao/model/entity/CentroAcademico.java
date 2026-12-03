package ucsal.ms_instituicao.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Mesmos campos do monolito: nome, coordenador e IES
@Getter
@Setter
@Entity
@Table(name = "centro_academico")
public class CentroAcademico extends EntidadeBase {

    @Column(nullable = false)
    private String nome;

    private String coordenador;

    // Varios Centros Academicos pertencem a uma IES (N:1)
    @ManyToOne
    @JoinColumn(name = "ies_id", nullable = false)
    private Ies ies;
}
