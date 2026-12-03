package ucsal.ms_curso.model.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ucsal.ms_curso.dto.CursoDTO;
import ucsal.ms_curso.model.entity.Curso;
import ucsal.ms_curso.model.entity.Status;
import ucsal.ms_curso.model.repository.CursoRepository;

import java.util.List;

@Service
public class CursoService {

    private final CursoRepository repository;

    public CursoService(CursoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<CursoDTO> listarTodos() {
        return repository.findAll().stream().map(CursoDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public CursoDTO buscarPorId(Long id) {
        return new CursoDTO(buscarEntidade(id));
    }

    @Transactional
    public CursoDTO criar(CursoDTO dto) {
        Curso curso = new Curso();
        copiarDados(dto, curso);
        return new CursoDTO(repository.save(curso));
    }

    @Transactional
    public CursoDTO atualizar(Long id, CursoDTO dto) {
        Curso curso = buscarEntidade(id);
        copiarDados(dto, curso);
        return new CursoDTO(repository.save(curso));
    }

    // Nao apaga do banco: apenas marca como INATIVO (igual ao monolito)
    @Transactional
    public CursoDTO inativar(Long id) {
        Curso curso = buscarEntidade(id);
        curso.setStatus(Status.INATIVO);
        return new CursoDTO(repository.save(curso));
    }

    public Curso buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso nao encontrado: " + id));
    }

    private void copiarDados(CursoDTO dto, Curso curso) {
        curso.setNome(dto.getNome());
        curso.setDescricao(dto.getDescricao());
        curso.setCargaHoraria(dto.getCargaHoraria());
    }
}
