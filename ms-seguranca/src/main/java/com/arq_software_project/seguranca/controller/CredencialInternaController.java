package com.arq_software_project.seguranca.controller;

import com.arq_software_project.seguranca.dto.AtualizacaoCredencialRequest;
import com.arq_software_project.seguranca.dto.CredencialResponse;
import com.arq_software_project.seguranca.dto.NovaCredencialRequest;
import com.arq_software_project.seguranca.dto.StatusCredencialRequest;
import com.arq_software_project.seguranca.service.CredencialService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

// API interna: só para o ms-docente (cabeçalho X-Internal-Key). Não deve ser exposta pelo gateway.
@RestController
@RequestMapping("/internal/credenciais")
@RequiredArgsConstructor
public class CredencialInternaController {

    private final CredencialService service;

    @GetMapping("/{docenteId}")
    public CredencialResponse buscar(@PathVariable Long docenteId) {
        return service.buscar(docenteId);
    }

    @PostMapping
    public ResponseEntity<CredencialResponse> criar(@RequestBody @Valid NovaCredencialRequest request) {
        CredencialResponse criada = service.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criada.docenteId())
                .toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @PutMapping("/{docenteId}")
    public CredencialResponse atualizar(@PathVariable Long docenteId,
                                        @RequestBody @Valid AtualizacaoCredencialRequest request) {
        return service.atualizar(docenteId, request);
    }

    @PatchMapping("/{docenteId}/status")
    public CredencialResponse alterarStatus(@PathVariable Long docenteId,
                                            @RequestBody @Valid StatusCredencialRequest request) {
        return service.alterarStatus(docenteId, request.ativo());
    }

    @DeleteMapping("/{docenteId}")
    public ResponseEntity<Void> excluir(@PathVariable Long docenteId) {
        service.excluir(docenteId);
        return ResponseEntity.noContent().build();
    }
}
