package com.arq_software_project.auditoria_service.dto;

import com.arq_software_project.auditoria_service.model.Auditoria;

import java.time.LocalDateTime;

public record LogAuditoriaResponse(
        Long id,
        LocalDateTime dataHora,
        String usuario,
        String perfis,
        AcaoAuditoria acao,
        String recurso,
        Long registroId,
        String metodo,
        String caminho,
        Integer statusHttp,
        Boolean sucesso
) {
    public static LogAuditoriaResponse from(Auditoria auditoria) {
        return new LogAuditoriaResponse(
                auditoria.getId(),
                auditoria.getDataHora(),
                auditoria.getUsuario(),
                auditoria.getPerfis(),
                auditoria.getAcao(),
                auditoria.getRecurso(),
                auditoria.getRegistroId(),
                auditoria.getMetodo(),
                auditoria.getCaminho(),
                auditoria.getStatusHttp(),
                auditoria.getSucesso()
        );
    }
}
