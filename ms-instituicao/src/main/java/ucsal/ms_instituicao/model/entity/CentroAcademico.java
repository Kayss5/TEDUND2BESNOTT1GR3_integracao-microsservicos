package ucsal.ms_instituicao.model.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "centro_academico")
public class CentroAcademico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
    private String curso;
    private String presidente;

    // Varios Centros Academicos pertencem a uma IES (N:1)
    @ManyToOne
    @JoinColumn(name = "ies_id", nullable = false)
    private Ies ies;
}
