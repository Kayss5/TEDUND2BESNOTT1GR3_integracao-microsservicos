package ucsal.ms_curso.model.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ucsal.ms_curso.dto.DisciplinaRequest;
import ucsal.ms_curso.dto.DisciplinaResponse;
import ucsal.ms_curso.exception.RecursoNaoEncontradoException;
import ucsal.ms_curso.model.entity.Disciplina;
import ucsal.ms_curso.model.entity.Status;
import ucsal.ms_curso.model.repository.DisciplinaRepository;

import java.util.List;

@Service
public class DisciplinaService {

    private final DisciplinaRepository repository;
    private final CursoService cursoService;

    public DisciplinaService(DisciplinaRepository repository, CursoService cursoService) {
        this.repository = repository;
        this.cursoService = cursoService;
    }

    @Transactional(readOnly = true)
    public List<DisciplinaResponse> listar(Status status) {
        List<Disciplina> disciplinas = status == null
                ? repository.findAll()
                : repository.findAllByStatus(status);
        return disciplinas.stream().map(DisciplinaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<DisciplinaResponse> listarPorCurso(Long cursoId) {
        cursoService.buscarEntidade(cursoId); // 404 se o curso nao existir
        return repository.findByCursoId(cursoId).stream().map(DisciplinaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DisciplinaResponse buscarPorId(Long id) {
        return DisciplinaResponse.from(buscarEntidade(id));
    }

    // RF012
    @Transactional
    public DisciplinaResponse cadastrar(DisciplinaRequest request) {
        Disciplina disciplina = new Disciplina();
        preencher(disciplina, request);
        return DisciplinaResponse.from(repository.save(disciplina));
    }

    // RF012
    @Transactional
    public DisciplinaResponse editar(Long id, DisciplinaRequest request) {
        Disciplina disciplina = buscarEntidade(id);
        preencher(disciplina, request);
        return DisciplinaResponse.from(disciplina);
    }

    // RF012 / RN007: a disciplina nao e excluida, apenas inativada
    @Transactional
    public DisciplinaResponse inativar(Long id) {
        Disciplina disciplina = buscarEntidade(id);
        disciplina.inativar();
        return DisciplinaResponse.from(disciplina);
    }

    private Disciplina buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Disciplina não encontrada: " + id));
    }

    private void preencher(Disciplina disciplina, DisciplinaRequest request) {
        disciplina.setSigla(request.sigla().trim());
        disciplina.setDescricao(request.descricao().trim());
        disciplina.setCargaHoraria(request.cargaHoraria());
        // RN006: vinculada obrigatoriamente a um unico Curso (404 se nao existir)
        disciplina.setCurso(cursoService.buscarEntidade(request.cursoId()));
    }
}
