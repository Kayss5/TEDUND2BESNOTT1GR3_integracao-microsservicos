package ucsal.ms_curso.model.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ucsal.ms_curso.dto.DisciplinaDTO;
import ucsal.ms_curso.model.entity.Disciplina;
import ucsal.ms_curso.model.repository.DisciplinaRepository;

import java.util.List;

@Service
@Transactional
public class DisciplinaService {

    private final DisciplinaRepository repository;
    private final CursoService cursoService;

    public DisciplinaService(DisciplinaRepository repository, CursoService cursoService) {
        this.repository = repository;
        this.cursoService = cursoService;
    }

    public List<DisciplinaDTO> listar() {
        return repository.findAll().stream().map(DisciplinaDTO::fromEntity).toList();
    }

    public List<DisciplinaDTO> listarPorCurso(Long cursoId) {
        cursoService.buscarEntidade(cursoId); // garante que o curso existe (404 se nao)
        return repository.findByCursoId(cursoId).stream().map(DisciplinaDTO::fromEntity).toList();
    }

    public DisciplinaDTO buscarPorId(Long id) {
        return DisciplinaDTO.fromEntity(buscarEntidade(id));
    }

    public DisciplinaDTO criar(DisciplinaDTO dto) {
        Disciplina disciplina = new Disciplina();
        preencher(disciplina, dto);
        return DisciplinaDTO.fromEntity(repository.save(disciplina));
    }

    public DisciplinaDTO atualizar(Long id, DisciplinaDTO dto) {
        Disciplina disciplina = buscarEntidade(id);
        preencher(disciplina, dto);
        return DisciplinaDTO.fromEntity(repository.save(disciplina));
    }

    public void deletar(Long id) {
        Disciplina disciplina = buscarEntidade(id);
        disciplina.getCurso().getDisciplinas().remove(disciplina);
        repository.delete(disciplina);
    }

    private Disciplina buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Disciplina nao encontrada"));
    }

    private void preencher(Disciplina disciplina, DisciplinaDTO dto) {
        if (dto.cursoId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cursoId e obrigatorio");
        }
        disciplina.setNome(dto.nome());
        disciplina.setCargaHoraria(dto.cargaHoraria());
        disciplina.setCurso(cursoService.buscarEntidade(dto.cursoId()));
    }
}
