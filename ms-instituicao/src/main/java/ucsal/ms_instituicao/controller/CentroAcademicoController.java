package ucsal.ms_instituicao.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ucsal.ms_instituicao.dto.CentroAcademicoRequest;
import ucsal.ms_instituicao.dto.CentroAcademicoResponse;
import ucsal.ms_instituicao.model.entity.Status;
import ucsal.ms_instituicao.model.service.CentroAcademicoService;

import java.net.URI;
import java.util.List;

// Mesmo contrato do CentroAcademicoController do monolito
@RestController
@RequestMapping("/api/centros-academicos")
public class CentroAcademicoController {

    private final CentroAcademicoService service;

    public CentroAcademicoController(CentroAcademicoService service) {
        this.service = service;
    }

    @GetMapping
    public List<CentroAcademicoResponse> listar(@RequestParam(required = false) Status status) {
        return service.listar(status);
    }

    @GetMapping("/{id}")
    public CentroAcademicoResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<CentroAcademicoResponse> cadastrar(@RequestBody @Valid CentroAcademicoRequest request) {
        CentroAcademicoResponse criado = service.cadastrar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{id}")
    public CentroAcademicoResponse editar(@PathVariable Long id, @RequestBody @Valid CentroAcademicoRequest request) {
        return service.editar(id, request);
    }

    @PatchMapping("/{id}/inativar")
    public CentroAcademicoResponse inativar(@PathVariable Long id) {
        return service.inativar(id);
    }
}
