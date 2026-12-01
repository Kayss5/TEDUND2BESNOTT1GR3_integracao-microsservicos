package ucsal.ms_curso.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ucsal.ms_curso.dto.DisciplinaDTO;
import ucsal.ms_curso.model.service.DisciplinaService;

import java.util.List;

@RestController
@RequestMapping("/disciplinas")
public class DisciplinaController {

    private final DisciplinaService service;

    public DisciplinaController(DisciplinaService service) {
        this.service = service;
    }

    @GetMapping
    public List<DisciplinaDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public DisciplinaDTO buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DisciplinaDTO criar(@RequestBody DisciplinaDTO dto) {
        return service.criar(dto);
    }

    @PutMapping("/{id}")
    public DisciplinaDTO atualizar(@PathVariable Long id, @RequestBody DisciplinaDTO dto) {
        return service.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletar(@PathVariable Long id) {
        service.deletar(id);
    }
}
