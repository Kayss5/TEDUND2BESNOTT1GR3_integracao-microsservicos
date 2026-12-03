package ucsal.ms_instituicao.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

// @Getter/@Setter em vez de @Data: evita toString/equals/hashCode em loop (IES -> CAs -> IES ...)
@Getter
@Setter
@Entity
@Table(name = "ies")
public class Ies extends EntidadeBase {

    @Column(nullable = false)
    private String nome;

    private String sigla;
    private String cnpj;
    private String endereco;

    // Uma IES possui varios Centros Academicos (1:N)
    @OneToMany(mappedBy = "ies")
    private List<CentroAcademico> centrosAcademicos = new ArrayList<>();
}
