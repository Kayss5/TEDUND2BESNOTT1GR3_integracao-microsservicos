package ucsal.ms_instituicao.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Mesmos campos da entidade IES do monolito
@Getter
@Setter
@Entity
@Table(name = "ies")
public class Ies extends EntidadeBase {

    private String sigla;
    private String nome;
    private String emailCentral;
    private String telefoneCentral;
    private String reitor;

    // RF002: texto livre com as pro-reitorias, uma por linha
    @Column(length = 1000)
    private String proReitorias;
}
