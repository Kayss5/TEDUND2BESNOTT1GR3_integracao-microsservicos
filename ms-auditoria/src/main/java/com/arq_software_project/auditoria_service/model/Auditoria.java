package com.arq_software_project.auditoria_service.model;

import com.arq_software_project.auditoria_service.dto.AcaoAuditoria;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "log_auditoria", indexes = {
        @Index(name = "idx_log_auditoria_data_hora", columnList = "dataHora"),
        @Index(name = "idx_log_auditoria_usuario", columnList = "usuario")
})
@Getter
@Setter
@NoArgsConstructor
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dataHora;

    @Column(nullable = false, updatable = false, length = 255)
    private String usuario;

    @Column(updatable = false, length = 255)
    private String perfis;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 30)
    private AcaoAuditoria acao;

    @Column(nullable = false, updatable = false, length = 100)
    private String recurso;

    @Column(updatable = false)
    private Long registroId;

    @Column(nullable = false, updatable = false, length = 10)
    private String metodo;

    @Column(nullable = false, updatable = false, length = 500)
    private String caminho;

    @Column(nullable = false, updatable = false)
    private Integer statusHttp;

    @Column(nullable = false, updatable = false)
    private Boolean sucesso;

    @PrePersist
    void antesDeSalvar() {
        if (dataHora == null) {
            dataHora = LocalDateTime.now();
        }
    }
}
