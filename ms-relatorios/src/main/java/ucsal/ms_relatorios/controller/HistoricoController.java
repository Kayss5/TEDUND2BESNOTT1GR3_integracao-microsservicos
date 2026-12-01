package ucsal.ms_relatorios.controller;

import org.springframework.web.bind.annotation.*;
import ucsal.ms_relatorios.dto.saida.RelatorioEmitidoResponse;
import ucsal.ms_relatorios.model.entity.enums.TipoRelatorio;
import ucsal.ms_relatorios.model.service.HistoricoService;

import java.util.List;

// Histórico dos relatórios emitidos (mais recentes primeiro)
@RestController
@RequestMapping("/api/relatorios/emitidos")
public class HistoricoController {

    private final HistoricoService service;

    public HistoricoController(HistoricoService service) {
        this.service = service;
    }

    // Ex.: /api/relatorios/emitidos?tipo=ESTRUTURA
    @GetMapping
    public List<RelatorioEmitidoResponse> listar(@RequestParam(required = false) TipoRelatorio tipo) {
        return service.listar(tipo);
    }

    @GetMapping("/{id}")
    public RelatorioEmitidoResponse buscarPorId(@PathVariable Long id) {
        return service.buscarPorId(id);
    }
}
