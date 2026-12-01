package disponibilidade.controller;

import disponibilidade.dto.InteresseDisciplinaRequest;
import disponibilidade.dto.InteresseDisciplinaResponse;
import disponibilidade.service.InteresseDisciplinaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/interesses-disciplinas")
public class InteresseDisciplinaController {

    private final InteresseDisciplinaService service;

    public InteresseDisciplinaController(InteresseDisciplinaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<InteresseDisciplinaResponse> criar(
            @Valid @RequestBody InteresseDisciplinaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(request));
    }

    @GetMapping
    public List<InteresseDisciplinaResponse> listar(
            @RequestParam(required = false) String semestre,
            @RequestParam(required = false) Long docenteId) {
        return service.listar(semestre, docenteId);
    }
}
