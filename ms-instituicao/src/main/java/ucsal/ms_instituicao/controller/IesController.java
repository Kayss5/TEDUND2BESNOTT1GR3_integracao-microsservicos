package ucsal.ms_instituicao.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ucsal.ms_instituicao.dto.CentroAcademicoResponse;
import ucsal.ms_instituicao.dto.IesRequest;
import ucsal.ms_instituicao.dto.IesResponse;
import ucsal.ms_instituicao.model.service.CentroAcademicoService;
import ucsal.ms_instituicao.model.service.IesService;

import java.util.List;

// Mesmo contrato do IesController do monolito
@RestController
@RequestMapping("/api/ies")
public class IesController {

    private final IesService service;
    private final CentroAcademicoService centroService;

    public IesController(IesService service, CentroAcademicoService centroService) {
        this.service = service;
        this.centroService = centroService;
    }

    @PostMapping
    public ResponseEntity<IesResponse> cadastrar(@Valid @RequestBody IesRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.cadastrar(request));
    }

    @GetMapping
    public ResponseEntity<List<IesResponse>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<IesResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    // Rota extra do microsservico: CAs de uma IES
    @GetMapping("/{id}/centros-academicos")
    public List<CentroAcademicoResponse> listarCentros(@PathVariable Long id) {
        return centroService.listarPorIes(id);
    }

    @PutMapping("/{id}")
    public ResponseEntity<IesResponse> atualizar(@PathVariable Long id, @Valid @RequestBody IesRequest request) {
        return ResponseEntity.ok(service.atualizar(id, request));
    }

    @PatchMapping("/{id}/inativar")
    public ResponseEntity<Void> inativar(@PathVariable Long id) {
        service.inativar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/ativar")
    public ResponseEntity<Void> ativar(@PathVariable Long id) {
        service.ativar(id);
        return ResponseEntity.noContent().build();
    }
}
