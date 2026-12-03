package ucsal.ms_instituicao.model.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ucsal.ms_instituicao.dto.IesDTO;
import ucsal.ms_instituicao.model.entity.Ies;
import ucsal.ms_instituicao.model.entity.Status;
import ucsal.ms_instituicao.model.repository.IesRepository;

import java.util.List;

@Service
public class IesService {

    private final IesRepository repository;

    public IesService(IesRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<IesDTO> listarTodos() {
        return repository.findAll().stream().map(IesDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public IesDTO buscarPorId(Long id) {
        return new IesDTO(buscarEntidade(id));
    }

    @Transactional
    public IesDTO criar(IesDTO dto) {
        Ies ies = new Ies();
        copiarDados(dto, ies);
        return new IesDTO(repository.save(ies));
    }

    @Transactional
    public IesDTO atualizar(Long id, IesDTO dto) {
        Ies ies = buscarEntidade(id);
        copiarDados(dto, ies);
        return new IesDTO(repository.save(ies));
    }

    // Nao apaga do banco: apenas marca como INATIVO (igual ao monolito)
    @Transactional
    public IesDTO inativar(Long id) {
        Ies ies = buscarEntidade(id);
        ies.setStatus(Status.INATIVO);
        return new IesDTO(repository.save(ies));
    }

    public Ies buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IES nao encontrada: " + id));
    }

    private void copiarDados(IesDTO dto, Ies ies) {
        ies.setNome(dto.getNome());
        ies.setSigla(dto.getSigla());
        ies.setCnpj(dto.getCnpj());
        ies.setEndereco(dto.getEndereco());
    }
}
