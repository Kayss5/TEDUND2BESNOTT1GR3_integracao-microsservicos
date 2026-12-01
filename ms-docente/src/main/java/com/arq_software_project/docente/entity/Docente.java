package com.arq_software_project.docente.entity;

import com.arq_software_project.docente.entity.enums.Perfil;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

// Diferenças para o monólito:
// - sem "senha": a credencial (hash BCrypt) é do ms-seguranca;
// - Centro Acadêmico pertence a outro microsserviço, então aqui fica só o id (sem FK entre bancos)
//   e uma cópia do nome para não chamar outro serviço em toda listagem.
@Getter
@Setter
@Entity
@Table(name = "docente")
public class Docente extends EntidadeBase {

    @Column(nullable = false, unique = true)
    private String matricula;

    @Column(nullable = false)
    private String nomeCompleto;

    @Column(nullable = false, unique = true)
    private String email;

    private String telefone;

    // RN009: o docente pode acumular perfis
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "docente_perfil", joinColumns = @JoinColumn(name = "docente_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "perfil", nullable = false)
    private Set<Perfil> perfis = new HashSet<>();

    // RF006: motivo da inatividade (afastamento, desligamento, suspensão contratual etc.)
    private String motivoInatividade;

    // RN005: vinculado obrigatoriamente a um único CA
    @Column(name = "centro_academico_id", nullable = false)
    private Long centroAcademicoId;

    @Column(name = "centro_academico_nome")
    private String centroAcademicoNome;
}
