package ucsal.ms_curso.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ucsal.ms_curso.dto.DisciplinaDTO;
import ucsal.ms_curso.model.service.DisciplinaService;

import java.util.List;

@RestController
@RequestMapping("/api/disciplinas")
public class DisciplinaController {

    private final DisciplinaService service;

    public DisciplinaController(DisciplinaService service) {
        this.service = service;
    }

    @GetMapping
    public List<DisciplinaDTO> listar() {
        return service.listarTodos();
    }

    @GetMapping("/{id}")
    public DisciplinaDTO buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<DisciplinaDTO> criar(@Valid @RequestBody DisciplinaDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PutMapping("/{id}")
    public DisciplinaDTO atualizar(@PathVariable Long id, @Valid @RequestBody DisciplinaDTO dto) {
        return service.atualizar(id, dto);
    }

    @PatchMapping("/{id}/inativar")
    public DisciplinaDTO inativar(@PathVariable Long id) {
        return service.inativar(id);
    }
}
