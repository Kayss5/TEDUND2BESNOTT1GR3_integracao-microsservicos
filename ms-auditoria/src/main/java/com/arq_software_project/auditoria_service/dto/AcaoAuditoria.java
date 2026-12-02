package com.arq_software_project.auditoria_service.dto;

/** Tipos de ação registrados na auditoria (contrato com o API Gateway e com o front Angular). */
public enum AcaoAuditoria {
    CADASTRO,
    EDICAO,
    INATIVACAO,
    ATIVACAO,
    OUTRA
}
