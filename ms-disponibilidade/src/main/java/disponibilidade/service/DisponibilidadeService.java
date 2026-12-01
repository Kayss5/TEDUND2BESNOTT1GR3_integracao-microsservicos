package disponibilidade.service;

import disponibilidade.dto.DisponibilidadeRequest;
import disponibilidade.dto.DisponibilidadeResponse;
import disponibilidade.entity.DiaHorarioUsuario;
import disponibilidade.enums.Status;
import disponibilidade.exception.RegraNegocioException;
import disponibilidade.exception.RecursoNaoEncontradoException;
import disponibilidade.repository.DiaHorarioUsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class DisponibilidadeService {

    private final DiaHorarioUsuarioRepository repository;
    private final ValidadorDisponibilidade validador;

    public DisponibilidadeService(DiaHorarioUsuarioRepository repository, ValidadorDisponibilidade validador) {
        this.repository = repository;
        this.validador = validador;
    }

    @Transactional
    public DisponibilidadeResponse criar(DisponibilidadeRequest request) {
        String semestre = request.semestre().trim();
        if (!request.horarioInicio().isBefore(request.horarioFim())) {
            throw new RegraNegocioException("O horário de início deve ser anterior ao horário de fim");
        }

        boolean dentroDaGrade = request.gradeAtiva().stream()
                .anyMatch(item -> validador.validarIntervalo(request.dia(),
                        request.horarioInicio(), request.horarioFim(), semestre, item));

        if (!dentroDaGrade) {
            throw new RegraNegocioException(
                    "Disponibilidade não cabe em nenhum horário ATIVO da grade");
        }

        if (repository.existsByDocenteIdAndDiaAndHorarioInicioAndHorarioFimAndSemestreAndStatus(
                request.docenteId(), request.dia(), request.horarioInicio(),
                request.horarioFim(), semestre, Status.ATIVO)) {
            throw new RegraNegocioException("Disponibilidade já cadastrada");
        }

        DiaHorarioUsuario entity = new DiaHorarioUsuario();
        entity.setDia(request.dia());
        entity.setHorarioInicio(request.horarioInicio());
        entity.setHorarioFim(request.horarioFim());
        entity.setSemestre(semestre);
        entity.setDocenteId(request.docenteId());
        entity.setDocenteNome(request.docenteNome());
        entity.setDocenteMatricula(request.docenteMatricula());
        entity.setStatus(Status.ATIVO);
        return paraResponse(repository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<DisponibilidadeResponse> listar(String semestre, Long docenteId, Status status) {
        String filtroSemestre = semestre == null || semestre.isBlank() ? null : semestre.trim();
        return repository.buscar(filtroSemestre, docenteId, status).stream()
                .map(this::paraResponse)
                .sorted(Comparator
                        .comparing((DisponibilidadeResponse response) -> response.dia().ordinal())
                        .thenComparing(DisponibilidadeResponse::horarioInicio)
                        .thenComparing(DisponibilidadeResponse::horarioFim))
                .toList();
    }

    @Transactional(readOnly = true)
    public DisponibilidadeResponse buscarPorId(Long id) {
        return paraResponse(repository.findById(id).orElseThrow(
                () -> new RecursoNaoEncontradoException("Disponibilidade não encontrada")));
    }

    @Transactional
    public DisponibilidadeResponse inativar(Long id) {
        DiaHorarioUsuario entity = repository.findById(id).orElseThrow(
                () -> new RecursoNaoEncontradoException("Disponibilidade não encontrada"));
        entity.setStatus(Status.INATIVO);
        return paraResponse(repository.save(entity));
    }

    private DisponibilidadeResponse paraResponse(DiaHorarioUsuario entity) {
        return new DisponibilidadeResponse(
                entity.getId(), entity.getDia(), entity.getHorarioInicio(),
                entity.getHorarioFim(), entity.getSemestre(), entity.getStatus(),
                entity.getDocenteId(), entity.getDocenteNome(),
                entity.getDocenteMatricula(), entity.getDataCadastramento());
    }
}
