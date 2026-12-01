package ucsal.ms_instituicao.model.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "ies")
public class Ies {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
    private String sigla;
    private String cnpj;
    private String endereco;

    // Uma IES possui varios Centros Academicos (1:N)
    @OneToMany(mappedBy = "ies", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CentroAcademico> centrosAcademicos = new ArrayList<>();
}
