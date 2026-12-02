package com.arq_software_project.auditoria_service.service;

import com.arq_software_project.auditoria_service.dto.AcaoAuditoria;
import com.arq_software_project.auditoria_service.dto.AuditoriaRequest;
import com.arq_software_project.auditoria_service.dto.LogAuditoriaResponse;
import com.arq_software_project.auditoria_service.dto.PaginaResponse;
import com.arq_software_project.auditoria_service.model.Auditoria;
import com.arq_software_project.auditoria_service.repository.AuditoriaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AuditoriaService {

    static final int TAMANHO_MAXIMO = 100;

    private final AuditoriaRepository repository;

    public AuditoriaService(AuditoriaRepository repository) {
        this.repository = repository;
    }

    /** Grava uma operação enviada pelo API Gateway. Os textos são normalizados antes de salvar. */
    @Transactional
    public LogAuditoriaResponse registrar(AuditoriaRequest request) {
        Auditoria auditoria = new Auditoria();
        auditoria.setUsuario(request.usuario().trim());
        auditoria.setPerfis(request.perfis() == null ? null : request.perfis().trim());
        auditoria.setAcao(request.acao());
        auditoria.setRecurso(request.recurso().trim().toLowerCase(Locale.ROOT));
        auditoria.setRegistroId(request.registroId());
        auditoria.setMetodo(request.metodo().trim().toUpperCase(Locale.ROOT));
        auditoria.setCaminho(request.caminho().trim());
        auditoria.setStatusHttp(request.statusHttp());
        auditoria.setSucesso(request.sucesso());
        return LogAuditoriaResponse.from(repository.save(auditoria));
    }

    /** Consulta paginada (página começa em 0, tamanho limitado a 100); mais recentes primeiro. */
    @Transactional(readOnly = true)
    public PaginaResponse<LogAuditoriaResponse> listar(String usuario,
                                                       AcaoAuditoria acao,
                                                       String recurso,
                                                       LocalDate de,
                                                       LocalDate ate,
                                                       int pagina,
                                                       int tamanho) {
        if (de != null && ate != null && de.isAfter(ate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A data inicial não pode ser posterior à data final");
        }

        Specification<Auditoria> filtro = (root, query, cb) -> cb.conjunction();

        if (usuario != null && !usuario.isBlank()) {
            String padrao = "%" + escaparLike(usuario.trim().toLowerCase(Locale.ROOT)) + "%";
            filtro = filtro.and((root, query, cb) ->
                    cb.like(cb.lower(root.<String>get("usuario")), padrao, '\\'));
        }
        if (acao != null) {
            filtro = filtro.and((root, query, cb) -> cb.equal(root.get("acao"), acao));
        }
        if (recurso != null && !recurso.isBlank()) {
            String nomeRecurso = recurso.trim().toLowerCase(Locale.ROOT);
            filtro = filtro.and((root, query, cb) -> cb.equal(root.get("recurso"), nomeRecurso));
        }
        if (de != null) {
            LocalDateTime inicio = de.atStartOfDay();
            filtro = filtro.and((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.<LocalDateTime>get("dataHora"), inicio));
        }
        if (ate != null) {
            // A data final inclui o dia inteiro.
            LocalDateTime fimExclusivo = ate.plusDays(1).atStartOfDay();
            filtro = filtro.and((root, query, cb) ->
                    cb.lessThan(root.<LocalDateTime>get("dataHora"), fimExclusivo));
        }

        Pageable pageable = PageRequest.of(
                Math.max(pagina, 0),
                Math.min(Math.max(tamanho, 1), TAMANHO_MAXIMO),
                Sort.by(Sort.Direction.DESC, "dataHora", "id"));

        Page<LogAuditoriaResponse> resultado = repository.findAll(filtro, pageable)
                .map(LogAuditoriaResponse::from);
        return PaginaResponse.de(resultado);
    }

    private static String escaparLike(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
