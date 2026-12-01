package com.arq_software_project.seguranca.entity;

import com.arq_software_project.seguranca.entity.enums.Perfil;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

// Credencial de acesso de um docente. O id é o mesmo do docente no ms-docente (dono do cadastro).
// Matrícula, e-mail, nome, perfis e "ativo" são uma réplica mantida pelo ms-docente,
// para o login não depender de outro serviço. A senha só existe aqui, em hash BCrypt.
@Getter
@Setter
@Entity
@Table(name = "credencial")
public class Credencial {

    @Id
    @Column(name = "docente_id")
    private Long docenteId;

    @Column(nullable = false, unique = true)
    private String matricula;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String nomeCompleto;

    @Column(nullable = false, length = 60)
    private String senhaHash;

    // RF006: docente inativo não acessa o sistema
    @Column(nullable = false)
    private boolean ativo = true;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "credencial_perfil", joinColumns = @JoinColumn(name = "docente_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "perfil", nullable = false)
    private Set<Perfil> perfis = new HashSet<>();

    private LocalDateTime atualizadoEm;

    @PrePersist
    @PreUpdate
    void registrarAtualizacao() {
        this.atualizadoEm = LocalDateTime.now();
    }
}
