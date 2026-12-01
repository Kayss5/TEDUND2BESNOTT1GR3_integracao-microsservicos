package disponibilidade.service;

import disponibilidade.dto.InteresseDisciplinaRequest;
import disponibilidade.dto.InteresseDisciplinaResponse;
import disponibilidade.entity.InteresseDisciplina;
import disponibilidade.exception.RegraNegocioException;
import disponibilidade.repository.InteresseDisciplinaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InteresseDisciplinaService {

    private final InteresseDisciplinaRepository repository;

    public InteresseDisciplinaService(InteresseDisciplinaRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public InteresseDisciplinaResponse criar(InteresseDisciplinaRequest request) {
        String semestre = request.semestre().trim();
        if (repository.existsByDisciplinaIdAndSemestreAndDocenteId(
                request.disciplinaId(), semestre, request.docenteId())) {
            throw new RegraNegocioException(
                    "Disciplina já cadastrada como interesse neste semestre");
        }

        InteresseDisciplina entity = new InteresseDisciplina();
        entity.setDisciplinaId(request.disciplinaId());
        entity.setDisciplinaSigla(request.disciplinaSigla());
        entity.setDisciplinaDescricao(request.disciplinaDescricao());
        entity.setPrioridade(request.prioridade());
        entity.setSemestre(semestre);
        entity.setDocenteId(request.docenteId());
        return paraResponse(repository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<InteresseDisciplinaResponse> listar(String semestre, Long docenteId) {
        String filtroSemestre = semestre == null || semestre.isBlank() ? null : semestre.trim();
        return repository.buscar(filtroSemestre, docenteId).stream()
                .map(this::paraResponse)
                .toList();
    }

    private InteresseDisciplinaResponse paraResponse(InteresseDisciplina entity) {
        return new InteresseDisciplinaResponse(
                entity.getId(), entity.getDisciplinaId(), entity.getDisciplinaSigla(),
                entity.getDisciplinaDescricao(), entity.getPrioridade(),
                entity.getSemestre(), entity.getDocenteId());
    }
}
