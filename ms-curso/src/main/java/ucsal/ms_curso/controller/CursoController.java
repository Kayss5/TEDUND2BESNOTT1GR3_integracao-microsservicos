package ucsal.ms_curso.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ucsal.ms_curso.dto.CursoDTO;
import ucsal.ms_curso.dto.DisciplinaDTO;
import ucsal.ms_curso.model.service.CursoService;
import ucsal.ms_curso.model.service.DisciplinaService;

import java.util.List;

@RestController
@RequestMapping("/cursos")
public class CursoController {

    private final CursoService service;
    private final DisciplinaService disciplinaService;

    public CursoController(CursoService service, DisciplinaService disciplinaService) {
        this.service = service;
        this.disciplinaService = disciplinaService;
    }

    @GetMapping
    public List<CursoDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public CursoDTO buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @GetMapping("/{id}/disciplinas")
    public List<DisciplinaDTO> disciplinasDoCurso(@PathVariable Long id) {
        return disciplinaService.listarPorCurso(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CursoDTO criar(@RequestBody CursoDTO dto) {
        return service.criar(dto);
    }

    @PutMapping("/{id}")
    public CursoDTO atualizar(@PathVariable Long id, @RequestBody CursoDTO dto) {
        return service.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletar(@PathVariable Long id) {
        service.deletar(id);
    }
}
