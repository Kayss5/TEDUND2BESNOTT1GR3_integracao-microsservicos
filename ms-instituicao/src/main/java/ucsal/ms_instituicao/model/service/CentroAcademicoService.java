package ucsal.ms_instituicao.model.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ucsal.ms_instituicao.dto.CentroAcademicoDTO;
import ucsal.ms_instituicao.model.entity.CentroAcademico;
import ucsal.ms_instituicao.model.entity.Status;
import ucsal.ms_instituicao.model.repository.CentroAcademicoRepository;

import java.util.List;

@Service
public class CentroAcademicoService {

    private final CentroAcademicoRepository repository;
    private final IesService iesService;

    public CentroAcademicoService(CentroAcademicoRepository repository, IesService iesService) {
        this.repository = repository;
        this.iesService = iesService;
    }

    @Transactional(readOnly = true)
    public List<CentroAcademicoDTO> listarTodos() {
        return repository.findAll().stream().map(CentroAcademicoDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public List<CentroAcademicoDTO> listarPorIes(Long iesId) {
        iesService.buscarEntidade(iesId); // 404 se a IES nao existir
        return repository.findByIesId(iesId).stream().map(CentroAcademicoDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public CentroAcademicoDTO buscarPorId(Long id) {
        return new CentroAcademicoDTO(buscarEntidade(id));
    }

    @Transactional
    public CentroAcademicoDTO criar(CentroAcademicoDTO dto) {
        CentroAcademico ca = new CentroAcademico();
        copiarDados(dto, ca);
        return new CentroAcademicoDTO(repository.save(ca));
    }

    @Transactional
    public CentroAcademicoDTO atualizar(Long id, CentroAcademicoDTO dto) {
        CentroAcademico ca = buscarEntidade(id);
        copiarDados(dto, ca);
        return new CentroAcademicoDTO(repository.save(ca));
    }

    // Nao apaga do banco: apenas marca como INATIVO (igual ao monolito)
    @Transactional
    public CentroAcademicoDTO inativar(Long id) {
        CentroAcademico ca = buscarEntidade(id);
        ca.setStatus(Status.INATIVO);
        return new CentroAcademicoDTO(repository.save(ca));
    }

    private CentroAcademico buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Centro Academico nao encontrado: " + id));
    }

    private void copiarDados(CentroAcademicoDTO dto, CentroAcademico ca) {
        ca.setNome(dto.getNome());
        ca.setCoordenador(dto.getCoordenador());
        ca.setIes(iesService.buscarEntidade(dto.getIesId()));
    }
}
