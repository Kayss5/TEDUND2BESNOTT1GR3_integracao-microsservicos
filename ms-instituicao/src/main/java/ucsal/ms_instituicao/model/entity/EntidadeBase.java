package ucsal.ms_instituicao.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Campos comuns a todas as entidades (igual a EntidadeBase do monolito)
@Getter
@Setter
@MappedSuperclass
public abstract class EntidadeBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ATIVO;
}
