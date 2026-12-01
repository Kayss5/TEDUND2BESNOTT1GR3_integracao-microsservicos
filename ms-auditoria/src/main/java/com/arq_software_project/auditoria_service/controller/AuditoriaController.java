package com.arq_software_project.auditoria_service.controller;

import com.arq_software_project.auditoria_service.dto.AcaoAuditoria;
import com.arq_software_project.auditoria_service.dto.AuditoriaRequest;
import com.arq_software_project.auditoria_service.dto.LogAuditoriaResponse;
import com.arq_software_project.auditoria_service.dto.PaginaResponse;
import com.arq_software_project.auditoria_service.service.AuditoriaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/auditorias")
public class AuditoriaController {

    private final AuditoriaService service;

    public AuditoriaController(AuditoriaService service) {
        this.service = service;
    }

    /** Endpoint utilizado pelo Gateway para registrar uma operação auditada. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LogAuditoriaResponse registrar(@Valid @RequestBody AuditoriaRequest request) {
        return service.registrar(request);
    }

    /** RF007: consulta paginada dos logs, restrita ao perfil ADMINISTRADOR. */
    @GetMapping
    public PaginaResponse<LogAuditoriaResponse> listar(
            @RequestParam(required = false) String usuario,
            @RequestParam(required = false) AcaoAuditoria acao,
            @RequestParam(required = false) String recurso,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho
    ) {
        return service.listar(usuario, acao, recurso, de, ate, pagina, tamanho);
    }
}
