package ucsal.ms_mapa_final.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import ucsal.ms_mapa_final.model.entity.enums.StatusCadastro;

import java.time.LocalDateTime;

// Mesma base do monólito: id, data de cadastro e status (inativação em vez de exclusão - RN007)
@Getter
@MappedSuperclass
public abstract class EntidadeBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected Long id;

    @Column(updatable = false)
    protected LocalDateTime dataCadastramento;

    @Enumerated(EnumType.STRING)
    protected StatusCadastro status;

    public void ativar() {
        this.status = StatusCadastro.ATIVO;
    }

    public void inativar() {
        this.status = StatusCadastro.INATIVO;
    }

    @PrePersist
    protected void inicializar() {
        this.dataCadastramento = LocalDateTime.now();
        this.ativar();
    }
}
