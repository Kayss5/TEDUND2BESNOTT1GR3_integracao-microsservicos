package ucsal.ms_mapa_final.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ucsal.ms_mapa_final.dto.MapaFinalRequest;
import ucsal.ms_mapa_final.dto.MapaFinalResponse;
import ucsal.ms_mapa_final.model.entity.enums.StatusCadastro;
import ucsal.ms_mapa_final.model.service.MapaFinalService;

import java.util.List;

// Chamado somente pelo API Gateway. Mesmos caminhos do monólito (/api/mapa-final).
@RestController
@RequestMapping("/api/mapa-final")
public class MapaFinalController {

    private final MapaFinalService service;

    public MapaFinalController(MapaFinalService service) {
        this.service = service;
    }

    // Ex.: /api/mapa-final?semestre=2027.1&status=ATIVO
    @GetMapping
    public List<MapaFinalResponse> listar(@RequestParam @NotBlank String semestre,
                                          @RequestParam(required = false) StatusCadastro status) {
        return service.listar(semestre, status);
    }

    // Usado pelo gateway para saber os ids do vínculo antes de reativar
    @GetMapping("/{id}")
    public MapaFinalResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MapaFinalResponse cadastrar(@RequestBody @Valid MapaFinalRequest request) {
        return service.cadastrar(request);
    }

    @PutMapping("/{id}")
    public MapaFinalResponse editar(@PathVariable Long id, @RequestBody @Valid MapaFinalRequest request) {
        return service.editar(id, request);
    }

    @PatchMapping("/{id}/inativar")
    public MapaFinalResponse inativar(@PathVariable Long id) {
        return service.inativar(id);
    }

    @PatchMapping("/{id}/ativar")
    public MapaFinalResponse ativar(@PathVariable Long id) {
        return service.ativar(id);
    }
}
