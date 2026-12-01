package ucsal.ms_relatorios.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import ucsal.ms_relatorios.dto.entrada.*;
import ucsal.ms_relatorios.dto.saida.*;
import ucsal.ms_relatorios.model.entity.enums.TipoRelatorio;
import ucsal.ms_relatorios.model.service.HistoricoService;
import ucsal.ms_relatorios.model.service.RelatorioAdministradorService;
import ucsal.ms_relatorios.model.service.RelatorioColaboradorService;
import ucsal.ms_relatorios.model.service.RelatorioUsuarioService;

// Chamado somente pelo API Gateway (orquestração).
// O front continua fazendo GET /api/relatorios/... no gateway; o gateway busca os dados nos
// serviços donos e faz POST no mesmo caminho aqui, com esses dados no corpo.
// Este serviço não chama nenhum outro microsserviço.
@RestController
@RequestMapping("/api/relatorios")
public class RelatorioController {

    private final RelatorioAdministradorService administradorService;
    private final RelatorioColaboradorService colaboradorService;
    private final RelatorioUsuarioService usuarioService;
    private final HistoricoService historico;

    public RelatorioController(RelatorioAdministradorService administradorService,
                               RelatorioColaboradorService colaboradorService,
                               RelatorioUsuarioService usuarioService,
                               HistoricoService historico) {
        this.administradorService = administradorService;
        this.colaboradorService = colaboradorService;
        this.usuarioService = usuarioService;
        this.historico = historico;
    }

    // Requisito 5.1
    @PostMapping("/administrador/estrutura")
    public RelatorioEstruturaResponse estrutura(@RequestBody @Valid EstruturaRequest request) {
        RelatorioEstruturaResponse relatorio = administradorService.estrutura(request);
        historico.registrar(TipoRelatorio.ESTRUTURA, request.emitidoPor(), null, relatorio);
        return relatorio;
    }

    // Requisito 5.2
    @PostMapping("/administrador/docentes")
    public RelatorioDocentesResponse docentes(@RequestBody @Valid DocentesRequest request) {
        RelatorioDocentesResponse relatorio = administradorService.docentes(request);
        historico.registrar(TipoRelatorio.DOCENTES, request.emitidoPor(), null, relatorio);
        return relatorio;
    }

    // RF014
    @PostMapping("/colaborador/dias-horarios")
    public RelatorioDiasHorariosResponse diasHorarios(@RequestBody @Valid DiasHorariosRequest request) {
        RelatorioDiasHorariosResponse relatorio = colaboradorService.diasHorarios(request);
        historico.registrar(TipoRelatorio.DIAS_HORARIOS, request.emitidoPor(), request.semestre(), relatorio);
        return relatorio;
    }

    // RF015
    @PostMapping("/colaborador/mapa-disponibilidade")
    public MapaDisponibilidadeResponse mapaDisponibilidade(@RequestBody @Valid MapaDisponibilidadeRequest request) {
        MapaDisponibilidadeResponse relatorio = colaboradorService.mapaDisponibilidade(request);
        historico.registrar(TipoRelatorio.MAPA_DISPONIBILIDADE, request.emitidoPor(), request.semestre(), relatorio);
        return relatorio;
    }

    // RF018
    @PostMapping("/usuario")
    public RelatorioUsuarioResponse usuario(@RequestBody @Valid UsuarioRequest request) {
        RelatorioUsuarioResponse relatorio = usuarioService.relatorio(request);
        historico.registrar(TipoRelatorio.USUARIO, request.emitidoPor(), request.semestre(), relatorio);
        return relatorio;
    }
}
