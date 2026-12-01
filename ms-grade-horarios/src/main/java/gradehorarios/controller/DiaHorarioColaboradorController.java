package gradehorarios.controller;

import gradehorarios.dto.DiaHorarioColaboradorRequest;
import gradehorarios.dto.DiaHorarioColaboradorResponse;
import gradehorarios.enums.DiaSemana;
import gradehorarios.enums.Status;
import gradehorarios.service.DiaHorarioColaboradorService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/horarios-colaborador")
public class DiaHorarioColaboradorController {

    private final DiaHorarioColaboradorService service;

    public DiaHorarioColaboradorController(DiaHorarioColaboradorService service) {
        this.service = service;
    }

    @GetMapping
    public List<DiaHorarioColaboradorResponse> listar(
            @RequestParam(required = false) String semestre,
            @RequestParam(required = false) DiaSemana dia,
            @RequestParam(required = false) Status status) {
        return service.listar(semestre, dia, status);
    }

    @GetMapping("/{id}")
    public DiaHorarioColaboradorResponse buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<DiaHorarioColaboradorResponse> cadastrar(
            @Valid @RequestBody DiaHorarioColaboradorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.cadastrar(request));
    }

    @PatchMapping("/{id}/inativar")
    public DiaHorarioColaboradorResponse inativar(@PathVariable Long id) {
        return service.inativar(id);
    }

    @PatchMapping("/inativacao-dia")
    public List<DiaHorarioColaboradorResponse> inativarDia(
            @RequestParam @NotBlank String semestre,
            @RequestParam DiaSemana dia) {
        return service.inativarDia(semestre, dia);
    }
}
