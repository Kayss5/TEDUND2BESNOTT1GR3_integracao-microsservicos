package ucsal.ms_instituicao.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ucsal.ms_instituicao.dto.CentroAcademicoDTO;
import ucsal.ms_instituicao.model.service.CentroAcademicoService;

import java.util.List;

@RestController
@RequestMapping("/api/centros-academicos")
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
    public ResponseEntity<CentroAcademicoDTO> criar(@Valid @RequestBody CentroAcademicoDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PutMapping("/{id}")
    public CentroAcademicoDTO atualizar(@PathVariable Long id, @Valid @RequestBody CentroAcademicoDTO dto) {
        return service.atualizar(id, dto);
    }

    @PatchMapping("/{id}/inativar")
    public CentroAcademicoDTO inativar(@PathVariable Long id) {
        return service.inativar(id);
    }
}
