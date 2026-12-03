package ucsal.ms_instituicao.model.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ucsal.ms_instituicao.dto.IesRequest;
import ucsal.ms_instituicao.dto.IesResponse;
import ucsal.ms_instituicao.exception.RecursoNaoEncontradoException;
import ucsal.ms_instituicao.exception.RegraNegocioException;
import ucsal.ms_instituicao.model.entity.Ies;
import ucsal.ms_instituicao.model.repository.IesRepository;

import java.util.List;

@Service
public class IesService {

    private final IesRepository repository;

    public IesService(IesRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<IesResponse> listar() {
        return repository.findAll().stream().map(IesResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public IesResponse buscarPorId(Long id) {
        return IesResponse.from(buscarEntidade(id));
    }

    @Transactional
    public IesResponse cadastrar(IesRequest request) {
        String sigla = normalizarSigla(request.sigla());
        if (repository.existsBySigla(sigla)) {
            throw new RegraNegocioException("Já existe uma IES cadastrada com a sigla " + sigla);
        }
        Ies ies = new Ies();
        preencher(ies, request);
        return IesResponse.from(repository.save(ies));
    }

    @Transactional
    public IesResponse atualizar(Long id, IesRequest request) {
        Ies ies = buscarEntidade(id);
        String sigla = normalizarSigla(request.sigla());
        if (repository.existsBySiglaAndIdNot(sigla, id)) {
            throw new RegraNegocioException("Já existe uma IES cadastrada com a sigla " + sigla);
        }
        preencher(ies, request);
        return IesResponse.from(ies);
    }

    @Transactional
    public void ativar(Long id) {
        buscarEntidade(id).ativar();
    }

    // Nao apaga do banco: apenas marca como INATIVO (igual ao monolito)
    @Transactional
    public void inativar(Long id) {
        buscarEntidade(id).inativar();
    }

    public Ies buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("IES não encontrada: " + id));
    }

    private void preencher(Ies ies, IesRequest request) {
        ies.setSigla(normalizarSigla(request.sigla()));
        ies.setNome(request.nome());
        ies.setEmailCentral(request.emailCentral());
        ies.setTelefoneCentral(request.telefoneCentral());
        ies.setReitor(request.nomeReitor());
        ies.setProReitorias(request.proReitorias());
    }

    public static String normalizarSigla(String sigla) {
        return sigla.trim().toUpperCase();
    }
}
