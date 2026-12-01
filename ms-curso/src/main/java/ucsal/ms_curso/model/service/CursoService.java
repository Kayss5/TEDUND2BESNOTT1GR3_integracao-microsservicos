package ucsal.ms_curso.model.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ucsal.ms_curso.dto.CursoDTO;
import ucsal.ms_curso.model.entity.Curso;
import ucsal.ms_curso.model.repository.CursoRepository;

import java.util.List;

@Service
@Transactional
public class CursoService {

    private final CursoRepository repository;

    public CursoService(CursoRepository repository) {
        this.repository = repository;
    }

    public List<CursoDTO> listar() {
        return repository.findAll().stream().map(CursoDTO::fromEntity).toList();
    }

    public CursoDTO buscarPorId(Long id) {
        return CursoDTO.fromEntity(buscarEntidade(id));
    }

    public CursoDTO criar(CursoDTO dto) {
        Curso curso = new Curso();
        preencher(curso, dto);
        return CursoDTO.fromEntity(repository.save(curso));
    }

    public CursoDTO atualizar(Long id, CursoDTO dto) {
        Curso curso = buscarEntidade(id);
        preencher(curso, dto);
        return CursoDTO.fromEntity(repository.save(curso));
    }

    public void deletar(Long id) {
        repository.delete(buscarEntidade(id));
    }

    public Curso buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso nao encontrado"));
    }

    private void preencher(Curso curso, CursoDTO dto) {
        curso.setNome(dto.nome());
        curso.setDescricao(dto.descricao());
        curso.setCargaHoraria(dto.cargaHoraria());
    }
}
