package ucsal.ms_curso.model.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ucsal.ms_curso.dto.DisciplinaDTO;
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
    public List<DisciplinaDTO> listarTodos() {
        return repository.findAll().stream().map(DisciplinaDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public List<DisciplinaDTO> listarPorCurso(Long cursoId) {
        cursoService.buscarEntidade(cursoId); // 404 se o curso nao existir
        return repository.findByCursoId(cursoId).stream().map(DisciplinaDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public DisciplinaDTO buscarPorId(Long id) {
        return new DisciplinaDTO(buscarEntidade(id));
    }

    @Transactional
    public DisciplinaDTO criar(DisciplinaDTO dto) {
        Disciplina disciplina = new Disciplina();
        copiarDados(dto, disciplina);
        return new DisciplinaDTO(repository.save(disciplina));
    }

    @Transactional
    public DisciplinaDTO atualizar(Long id, DisciplinaDTO dto) {
        Disciplina disciplina = buscarEntidade(id);
        copiarDados(dto, disciplina);
        return new DisciplinaDTO(repository.save(disciplina));
    }

    // Nao apaga do banco: apenas marca como INATIVO (igual ao monolito)
    @Transactional
    public DisciplinaDTO inativar(Long id) {
        Disciplina disciplina = buscarEntidade(id);
        disciplina.setStatus(Status.INATIVO);
        return new DisciplinaDTO(repository.save(disciplina));
    }

    private Disciplina buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Disciplina nao encontrada: " + id));
    }

    private void copiarDados(DisciplinaDTO dto, Disciplina disciplina) {
        disciplina.setNome(dto.getNome());
        disciplina.setCargaHoraria(dto.getCargaHoraria());
        disciplina.setCurso(cursoService.buscarEntidade(dto.getCursoId()));
    }
}
