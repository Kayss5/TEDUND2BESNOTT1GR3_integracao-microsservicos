package ucsal.ms_curso.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ucsal.ms_curso.dto.DisciplinaRequest;
import ucsal.ms_curso.dto.DisciplinaResponse;
import ucsal.ms_curso.model.entity.Status;
import ucsal.ms_curso.model.service.DisciplinaService;

import java.net.URI;
import java.util.List;

// Mesmo contrato do DisciplinaController do monolito
@RestController
@RequestMapping("/api/disciplinas")
public class DisciplinaController {

    private final DisciplinaService service;

    public DisciplinaController(DisciplinaService service) {
        this.service = service;
    }

    @GetMapping
    public List<DisciplinaResponse> listar(@RequestParam(required = false) Status status) {
        return service.listar(status);
    }

    @GetMapping("/{id}")
    public DisciplinaResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<DisciplinaResponse> cadastrar(@RequestBody @Valid DisciplinaRequest request) {
        DisciplinaResponse criada = service.cadastrar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criada.id())
                .toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @PutMapping("/{id}")
    public DisciplinaResponse editar(@PathVariable Long id, @RequestBody @Valid DisciplinaRequest request) {
        return service.editar(id, request);
    }

    @PatchMapping("/{id}/inativar")
    public DisciplinaResponse inativar(@PathVariable Long id) {
        return service.inativar(id);
    }
}
