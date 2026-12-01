package disponibilidade.controller;

import disponibilidade.dto.DisponibilidadeRequest;
import disponibilidade.dto.DisponibilidadeResponse;
import disponibilidade.enums.Status;
import disponibilidade.service.DisponibilidadeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/horarios-usuario")
public class DisponibilidadeController {

    private final DisponibilidadeService service;

    public DisponibilidadeController(DisponibilidadeService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<DisponibilidadeResponse> criar(
            @Valid @RequestBody DisponibilidadeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(request));
    }

    @GetMapping
    public List<DisponibilidadeResponse> listar(
            @RequestParam(required = false) String semestre,
            @RequestParam(required = false) Long docenteId,
            @RequestParam(required = false) Status status) {
        return service.listar(semestre, docenteId, status);
    }

    @GetMapping("/{id}")
    public DisponibilidadeResponse buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PatchMapping("/{id}/inativar")
    public DisponibilidadeResponse inativar(@PathVariable Long id) {
        return service.inativar(id);
    }
}
