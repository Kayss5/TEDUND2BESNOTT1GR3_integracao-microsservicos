package ucsal.ms_instituicao.model.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

// Campos comuns a todas as entidades (igual a EntidadeBase do monolito)
@Getter
@MappedSuperclass
public abstract class EntidadeBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private LocalDateTime dataCadastramento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    public void ativar() {
        this.status = Status.ATIVO;
    }

    // Nao ha exclusao fisica: o registro so e marcado como INATIVO
    public void inativar() {
        this.status = Status.INATIVO;
    }

    @PrePersist
    protected void inicializar() {
        this.dataCadastramento = LocalDateTime.now();
        ativar();
    }
}
