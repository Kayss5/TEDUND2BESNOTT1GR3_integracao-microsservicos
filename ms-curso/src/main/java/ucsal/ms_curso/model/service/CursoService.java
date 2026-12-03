package ucsal.ms_curso.model.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ucsal.ms_curso.dto.CursoRequest;
import ucsal.ms_curso.dto.CursoResponse;
import ucsal.ms_curso.exception.RecursoNaoEncontradoException;
import ucsal.ms_curso.model.entity.Curso;
import ucsal.ms_curso.model.entity.Status;
import ucsal.ms_curso.model.repository.CursoRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CursoService {

    private final CursoRepository repository;

    public CursoService(CursoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<CursoResponse> listar(Status status) {
        List<Curso> cursos = status == null
                ? repository.findAll()
                : repository.findAllByStatus(status);
        return cursos.stream().map(CursoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CursoResponse buscarPorId(Long id) {
        return CursoResponse.from(buscarEntidade(id));
    }

    // RF004
    @Transactional
    public CursoResponse cadastrar(CursoRequest request) {
        Curso curso = new Curso();
        preencher(curso, request);
        return CursoResponse.from(repository.save(curso));
    }

    // RF004
    @Transactional
    public CursoResponse editar(Long id, CursoRequest request) {
        Curso curso = buscarEntidade(id);
        preencher(curso, request);
        return CursoResponse.from(curso);
    }

    // RF004 / RN007: o curso nao e excluido, apenas inativado
    @Transactional
    public CursoResponse inativar(Long id) {
        Curso curso = buscarEntidade(id);
        curso.inativar();
        return CursoResponse.from(curso);
    }

    public Curso buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Curso não encontrado: " + id));
    }

    private void preencher(Curso curso, CursoRequest request) {
        curso.setSigla(request.sigla().trim());
        curso.setDescricao(request.descricao().trim());
        // Turnos como texto, sem repeticao e na ordem do enum (igual ao monolito)
        curso.setTurnos(request.turnos().stream()
                .distinct()
                .sorted()
                .map(Enum::name)
                .collect(Collectors.joining(",")));
        curso.setCoordenador(request.coordenador().trim());
        // RN004: o CA fica no ms-instituicao. Nao chamamos outro servico: o API gateway
        // valida o CA e envia o nome; aqui so guardamos o id e a copia do nome.
        curso.setCentroAcademicoId(request.centroAcademicoId());
        curso.setCentroAcademicoNome(request.centroAcademicoNome());
    }
}
