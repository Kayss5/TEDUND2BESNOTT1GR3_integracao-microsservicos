package ucsal.ms_instituicao.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ucsal.ms_instituicao.dto.CentroAcademicoDTO;
import ucsal.ms_instituicao.dto.IesDTO;
import ucsal.ms_instituicao.model.service.CentroAcademicoService;
import ucsal.ms_instituicao.model.service.IesService;

import java.util.List;

@RestController
@RequestMapping("/ies")
public class IesController {

    private final IesService service;
    private final CentroAcademicoService centroService;

    public IesController(IesService service, CentroAcademicoService centroService) {
        this.service = service;
        this.centroService = centroService;
    }

    @GetMapping
    public List<IesDTO> listar() {
        return service.listarTodos();
    }

    @GetMapping("/{id}")
    public IesDTO buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @GetMapping("/{id}/centros-academicos")
    public List<CentroAcademicoDTO> listarCentros(@PathVariable Long id) {
        return centroService.listarPorIes(id);
    }

    @PostMapping
    public ResponseEntity<IesDTO> criar(@RequestBody IesDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PutMapping("/{id}")
    public IesDTO atualizar(@PathVariable Long id, @RequestBody IesDTO dto) {
        return service.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }
}
