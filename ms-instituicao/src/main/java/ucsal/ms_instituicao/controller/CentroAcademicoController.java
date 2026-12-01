package ucsal.ms_instituicao.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ucsal.ms_instituicao.dto.CentroAcademicoDTO;
import ucsal.ms_instituicao.model.service.CentroAcademicoService;

import java.util.List;

@RestController
@RequestMapping("/centros-academicos")
public class CentroAcademicoController {

    private final CentroAcademicoService service;

    public CentroAcademicoController(CentroAcademicoService service) {
        this.service = service;
    }

    @GetMapping
    public List<CentroAcademicoDTO> listar() {
        return service.listarTodos();
    }

    @GetMapping("/{id}")
    public CentroAcademicoDTO buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<CentroAcademicoDTO> criar(@RequestBody CentroAcademicoDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PutMapping("/{id}")
    public CentroAcademicoDTO atualizar(@PathVariable Long id, @RequestBody CentroAcademicoDTO dto) {
        return service.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }
}
