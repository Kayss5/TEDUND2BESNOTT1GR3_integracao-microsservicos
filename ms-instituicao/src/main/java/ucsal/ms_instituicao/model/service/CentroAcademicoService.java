package ucsal.ms_instituicao.model.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ucsal.ms_instituicao.dto.CentroAcademicoRequest;
import ucsal.ms_instituicao.dto.CentroAcademicoResponse;
import ucsal.ms_instituicao.exception.RecursoNaoEncontradoException;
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
    public List<CentroAcademicoResponse> listar(Status status) {
        List<CentroAcademico> centros = status == null
                ? repository.findAll()
                : repository.findAllByStatus(status);
        return centros.stream().map(CentroAcademicoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CentroAcademicoResponse> listarPorIes(Long iesId) {
        iesService.buscarEntidade(iesId); // 404 se a IES nao existir
        return repository.findByIesId(iesId).stream().map(CentroAcademicoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CentroAcademicoResponse buscarPorId(Long id) {
        return CentroAcademicoResponse.from(buscarEntidade(id));
    }

    // RF003
    @Transactional
    public CentroAcademicoResponse cadastrar(CentroAcademicoRequest request) {
        CentroAcademico ca = new CentroAcademico();
        preencher(ca, request);
        return CentroAcademicoResponse.from(repository.save(ca));
    }

    // RF003
    @Transactional
    public CentroAcademicoResponse editar(Long id, CentroAcademicoRequest request) {
        CentroAcademico ca = buscarEntidade(id);
        preencher(ca, request);
        return CentroAcademicoResponse.from(ca);
    }

    // RF003 / RN007: o CA nao e excluido, apenas inativado
    @Transactional
    public CentroAcademicoResponse inativar(Long id) {
        CentroAcademico ca = buscarEntidade(id);
        ca.inativar();
        return CentroAcademicoResponse.from(ca);
    }

    private void preencher(CentroAcademico ca, CentroAcademicoRequest request) {
        ca.setNome(request.nome().trim());
        ca.setEmailCentral(request.emailCentral());
        ca.setTelefoneCentral(request.telefoneCentral());
        // RN002: um unico coordenador por CA
        ca.setCoordenador(request.coordenador().trim());
        // RN003: vinculado obrigatoriamente a uma unica IES (404 se nao existir)
        ca.setIes(iesService.buscarEntidade(request.iesId()));
    }

    private CentroAcademico buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Centro Acadêmico não encontrado: " + id));
    }
}
