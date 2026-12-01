package ucsal.ms_instituicao.model.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ucsal.ms_instituicao.dto.CentroAcademicoDTO;
import ucsal.ms_instituicao.model.entity.CentroAcademico;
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

    @Transactional
    public void deletar(Long id) {
        CentroAcademico ca = buscarEntidade(id);
        ca.getIes().getCentrosAcademicos().remove(ca);
        repository.delete(ca);
    }

    private CentroAcademico buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Centro Academico nao encontrado: " + id));
    }

    private void copiarDados(CentroAcademicoDTO dto, CentroAcademico ca) {
        ca.setNome(dto.getNome());
        ca.setCurso(dto.getCurso());
        ca.setPresidente(dto.getPresidente());
        ca.setIes(iesService.buscarEntidade(dto.getIesId()));
    }
}
