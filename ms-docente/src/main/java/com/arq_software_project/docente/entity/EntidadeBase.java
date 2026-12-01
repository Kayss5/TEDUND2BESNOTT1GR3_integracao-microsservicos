package com.arq_software_project.docente.entity;

import com.arq_software_project.docente.entity.enums.StatusCadastro;
import jakarta.persistence.*;
import lombok.Getter;
import java.time.LocalDateTime;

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
