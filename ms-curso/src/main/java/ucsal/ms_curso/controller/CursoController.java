package ucsal.ms_curso.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ucsal.ms_curso.dto.CursoDTO;
import ucsal.ms_curso.dto.DisciplinaDTO;
import ucsal.ms_curso.model.service.CursoService;
import ucsal.ms_curso.model.service.DisciplinaService;

import java.util.List;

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
    public List<CursoDTO> listar() {
        return service.listarTodos();
    }

    @GetMapping("/{id}")
    public CursoDTO buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @GetMapping("/{id}/disciplinas")
    public List<DisciplinaDTO> listarDisciplinas(@PathVariable Long id) {
        return disciplinaService.listarPorCurso(id);
    }

    @PostMapping
    public ResponseEntity<CursoDTO> criar(@Valid @RequestBody CursoDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PutMapping("/{id}")
    public CursoDTO atualizar(@PathVariable Long id, @Valid @RequestBody CursoDTO dto) {
        return service.atualizar(id, dto);
    }

    @PatchMapping("/{id}/inativar")
    public CursoDTO inativar(@PathVariable Long id) {
        return service.inativar(id);
    }
}
