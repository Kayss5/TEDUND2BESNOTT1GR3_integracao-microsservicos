package com.arq_software_project.docente.controller;

import com.arq_software_project.docente.dto.DocenteInativacaoRequest;
import com.arq_software_project.docente.dto.DocenteRequest;
import com.arq_software_project.docente.dto.DocenteResponse;
import com.arq_software_project.docente.dto.DocenteResumoResponse;
import com.arq_software_project.docente.entity.enums.StatusCadastro;
import com.arq_software_project.docente.service.DocenteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/docentes")
@RequiredArgsConstructor
public class DocenteController {

    private final DocenteService service;

    @GetMapping
    public List<DocenteResponse> listar(@RequestParam(required = false) StatusCadastro status) {
        return service.listar(status);
    }

    // Ex.: GET /api/docentes/lote?ids=1,2,3
    @GetMapping("/lote")
    public List<DocenteResumoResponse> buscarLote(@RequestParam @NotEmpty List<Long> ids) {
        return service.buscarLote(ids);
    }

    @GetMapping("/{id}")
    public DocenteResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<DocenteResponse> cadastrar(@RequestBody @Valid DocenteRequest request) {
        DocenteResponse criado = service.cadastrar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{id}")
    public DocenteResponse editar(@PathVariable Long id, @RequestBody @Valid DocenteRequest request) {
        return service.editar(id, request);
    }

    @PatchMapping("/{id}/inativar")
    public DocenteResponse inativar(@PathVariable Long id, @RequestBody @Valid DocenteInativacaoRequest request) {
        return service.inativar(id, request);
    }
}
