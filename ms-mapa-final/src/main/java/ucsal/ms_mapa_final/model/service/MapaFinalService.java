package ucsal.ms_mapa_final.model.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ucsal.ms_mapa_final.dto.MapaFinalRequest;
import ucsal.ms_mapa_final.dto.MapaFinalResponse;
import ucsal.ms_mapa_final.exception.RecursoNaoEncontradoException;
import ucsal.ms_mapa_final.exception.RegraNegocioException;
import ucsal.ms_mapa_final.model.entity.MapaFinal;
import ucsal.ms_mapa_final.model.entity.enums.StatusCadastro;
import ucsal.ms_mapa_final.model.repository.MapaFinalRepository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

// Regras que dependem só dos dados deste serviço ficam aqui (horário já ocupado).
// Regras que dependem de outros serviços (disponibilidade, docente e disciplina ATIVOS - item 8.1.1)
// são validadas pelo API Gateway antes de chamar este serviço.
@Service
public class MapaFinalService {

    // SEG a SAB, depois horário de início, depois nome do docente
    private static final Comparator<MapaFinal> ORDEM = Comparator
            .comparing(MapaFinal::getDia)
            .thenComparing(MapaFinal::getHorarioInicio)
            .thenComparing(MapaFinal::getDocenteNome, Comparator.nullsLast(Comparator.naturalOrder()));

    private final MapaFinalRepository repository;

    public MapaFinalService(MapaFinalRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<MapaFinalResponse> listar(String semestre, StatusCadastro status) {
        return repository.findAllBySemestre(semestre.trim()).stream()
                .filter(m -> status == null || m.getStatus() == status)
                .sorted(ORDEM)
                .map(MapaFinalResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MapaFinalResponse buscarPorId(Long id) {
        return MapaFinalResponse.from(buscar(id));
    }

    // Item 8: cadastrar
    @Transactional
    public MapaFinalResponse cadastrar(MapaFinalRequest request) {
        if (repository.existsByDiaHorarioUsuarioIdAndStatus(request.diaHorarioUsuarioId(), StatusCadastro.ATIVO)) {
            throw new RegraNegocioException("Esse horário do docente já está ocupado no Mapa Final");
        }
        MapaFinal mapa = new MapaFinal();
        preencher(mapa, request);
        return MapaFinalResponse.from(repository.save(mapa));
    }

    // Item 8: editar (trocar a disciplina e/ou o horário)
    @Transactional
    public MapaFinalResponse editar(Long id, MapaFinalRequest request) {
        MapaFinal mapa = buscar(id);
        verificarHorarioLivre(request.diaHorarioUsuarioId(), id);
        preencher(mapa, request);
        return MapaFinalResponse.from(mapa);
    }

    // Item 8: inativar (não há exclusão física - RN007)
    @Transactional
    public MapaFinalResponse inativar(Long id) {
        MapaFinal mapa = buscar(id);
        mapa.inativar();
        return MapaFinalResponse.from(mapa);
    }

    @Transactional
    public MapaFinalResponse ativar(Long id) {
        MapaFinal mapa = buscar(id);
        verificarHorarioLivre(mapa.getDiaHorarioUsuarioId(), id);
        mapa.ativar();
        return MapaFinalResponse.from(mapa);
    }

    private void verificarHorarioLivre(Long diaHorarioUsuarioId, Long idAtual) {
        if (repository.existsByDiaHorarioUsuarioIdAndStatusAndIdNot(
                diaHorarioUsuarioId, StatusCadastro.ATIVO, idAtual)) {
            throw new RegraNegocioException("Esse horário do docente já está ocupado no Mapa Final");
        }
    }

    private void preencher(MapaFinal mapa, MapaFinalRequest request) {
        if (!request.horarioFim().isAfter(request.horarioInicio())) {
            throw new RegraNegocioException("O horário de fim deve ser depois do horário de início");
        }
        mapa.setDiaHorarioUsuarioId(request.diaHorarioUsuarioId());
        mapa.setDocenteId(request.docenteId());
        mapa.setDisciplinaId(request.disciplinaId());
        mapa.setSemestre(request.semestre().trim());
        mapa.setDia(request.dia());
        mapa.setHorarioInicio(request.horarioInicio());
        mapa.setHorarioFim(request.horarioFim());
        mapa.setDocenteNome(request.docenteNome());
        mapa.setMatricula(request.matricula());
        mapa.setDisciplinaSigla(request.disciplinaSigla());
        mapa.setDisciplinaDescricao(request.disciplinaDescricao());
        mapa.setDataGeracao(LocalDate.now());
    }

    private MapaFinal buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Registro do Mapa Final não encontrado: " + id));
    }
}
