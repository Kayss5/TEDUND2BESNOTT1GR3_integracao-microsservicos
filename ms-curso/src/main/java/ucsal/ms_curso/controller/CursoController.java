package ucsal.ms_curso.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ucsal.ms_curso.dto.CursoRequest;
import ucsal.ms_curso.dto.CursoResponse;
import ucsal.ms_curso.dto.DisciplinaResponse;
import ucsal.ms_curso.model.entity.Status;
import ucsal.ms_curso.model.service.CursoService;
import ucsal.ms_curso.model.service.DisciplinaService;

import java.net.URI;
import java.util.List;

// Mesmo contrato do CursoController do monolito
@RestController
@RequestMapping("/api/cursos")
public class CursoController {

    private final CursoService service;
    private final DisciplinaService disciplinaService;

    public CursoController(CursoService service, DisciplinaService disciplinaService) {
        this.service = service;
        this.disciplinaService = disciplinaService;
    }

    @GetMapping
    public List<CursoResponse> listar(@RequestParam(required = false) Status status) {
        return service.listar(status);
    }

    @GetMapping("/{id}")
    public CursoResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    // Rota extra do microsservico: disciplinas de um curso
    @GetMapping("/{id}/disciplinas")
    public List<DisciplinaResponse> listarDisciplinas(@PathVariable Long id) {
        return disciplinaService.listarPorCurso(id);
    }

    @PostMapping
    public ResponseEntity<CursoResponse> cadastrar(@RequestBody @Valid CursoRequest request) {
        CursoResponse criado = service.cadastrar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{id}")
    public CursoResponse editar(@PathVariable Long id, @RequestBody @Valid CursoRequest request) {
        return service.editar(id, request);
    }

    @PatchMapping("/{id}/inativar")
    public CursoResponse inativar(@PathVariable Long id) {
        return service.inativar(id);
    }
}
