package com.arq_software_project.docente.service;

import com.arq_software_project.docente.client.CentroAcademicoClient.CentroAcademicoResumo;
import com.arq_software_project.docente.client.CentroAcademicoValidador;
import com.arq_software_project.docente.client.CredencialSincronizador;
import com.arq_software_project.docente.dto.DocenteInativacaoRequest;
import com.arq_software_project.docente.dto.DocenteRequest;
import com.arq_software_project.docente.dto.DocenteResponse;
import com.arq_software_project.docente.dto.DocenteResumoResponse;
import com.arq_software_project.docente.entity.Docente;
import com.arq_software_project.docente.entity.enums.Perfil;
import com.arq_software_project.docente.entity.enums.StatusCadastro;
import com.arq_software_project.docente.exception.RecursoNaoEncontradoException;
import com.arq_software_project.docente.exception.RegraNegocioException;
import com.arq_software_project.docente.repository.DocenteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DocenteService {

    private static final Sort POR_NOME = Sort.by("nomeCompleto");
    private static final int MAXIMO_LOTE = 200;

    private final DocenteRepository docenteRepository;
    private final CredencialSincronizador credencialSincronizador;
    private final CentroAcademicoValidador centroAcademicoValidador;

    @Transactional(readOnly = true)
    public List<DocenteResponse> listar(StatusCadastro status) {
        List<Docente> docentes = status == null
                ? docenteRepository.findAll(POR_NOME)
                : docenteRepository.findAllByStatus(status, POR_NOME);
        return docentes.stream().map(DocenteResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DocenteResponse buscarPorId(Long id) {
        return DocenteResponse.from(buscarEntidade(id));
    }

    // Para os outros microsserviços: vários docentes numa chamada só (evita N chamadas HTTP)
    @Transactional(readOnly = true)
    public List<DocenteResumoResponse> buscarLote(Collection<Long> ids) {
        Set<Long> distintos = Set.copyOf(ids);
        if (distintos.size() > MAXIMO_LOTE) {
            throw new RegraNegocioException("Informe no máximo " + MAXIMO_LOTE + " ids por consulta");
        }
        return docenteRepository.findAllByIdIn(distintos, POR_NOME).stream()
                .map(DocenteResumoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocenteResumoResponse buscarResumo(Long id) {
        return DocenteResumoResponse.from(buscarEntidade(id));
    }

    // RF005: cadastra o docente aqui e a credencial (senha BCrypt) no ms-seguranca.
    // Se qualquer parte falhar, nada fica gravado (rollback local + compensação no ms-seguranca).
    @Transactional
    public DocenteResponse cadastrar(DocenteRequest request) {
        if (request.senha() == null || request.senha().isBlank()) {
            throw new RegraNegocioException("A senha é obrigatória no cadastro");
        }
        // A matrícula é o login (RF001), então não pode se repetir
        if (docenteRepository.existsByMatriculaIgnoreCase(request.matricula().trim())) {
            throw new RegraNegocioException("Já existe um docente com a matrícula " + request.matricula().trim());
        }
        if (docenteRepository.existsByEmailIgnoreCase(request.email().trim())) {
            throw new RegraNegocioException("Já existe um docente com o e-mail " + request.email().trim());
        }
        CentroAcademicoResumo ca = centroAcademicoValidador.validar(request.centroAcademicoId(), request.centroAcademicoNome());

        Docente docente = new Docente();
        preencher(docente, request, ca);
        // RF005: o docente é cadastrado com perfil COLABORADOR
        // Atores: "Usuário: docente cadastrado" -> todo docente também é USUARIO
        // RN009: pode acumular os demais perfis enviados
        if (request.perfis() != null) {
            docente.getPerfis().addAll(request.perfis());
        }
        docente.getPerfis().add(Perfil.COLABORADOR);
        docente.getPerfis().add(Perfil.USUARIO);

        // Grava já (sem confirmar) para ter o id que a credencial vai usar
        docente = docenteRepository.saveAndFlush(docente);
        // Registrado ANTES da chamada: cobre também o caso de timeout em que o ms-seguranca criou a credencial
        compensarCredencialSeDesfeito(docente.getId());
        credencialSincronizador.criar(docente, request.senha());
        return DocenteResponse.from(docente);
    }

    @Transactional
    public DocenteResponse editar(Long id, DocenteRequest request) {
        Docente docente = buscarEntidade(id);
        // A matrícula é o login (RF001), então não pode se repetir
        if (docenteRepository.existsByMatriculaIgnoreCaseAndIdNot(request.matricula().trim(), id)) {
            throw new RegraNegocioException("Já existe um docente com a matrícula " + request.matricula().trim());
        }
        if (docenteRepository.existsByEmailIgnoreCaseAndIdNot(request.email().trim(), id)) {
            throw new RegraNegocioException("Já existe um docente com o e-mail " + request.email().trim());
        }
        CentroAcademicoResumo ca = centroAcademicoValidador.validar(request.centroAcademicoId(), request.centroAcademicoNome());
        preencher(docente, request, ca);
        // Sem "perfis" no corpo, os perfis atuais são mantidos (ex.: o administrador inicial)
        // Com "perfis", eles substituem os atuais exatamente como enviados (RN009)
        if (request.perfis() != null) {
            if (request.perfis().isEmpty()) {
                throw new RegraNegocioException("Informe ao menos um perfil de acesso");
            }
            docente.getPerfis().clear();
            docente.getPerfis().addAll(request.perfis());
        }
        docenteRepository.flush();
        // Falhou no ms-seguranca -> exceção -> rollback da edição aqui também
        credencialSincronizador.atualizar(docente, request.senha());
        return DocenteResponse.from(docente);
    }

    // RF006: inativa o docente registrando o motivo e bloqueia o login no ms-seguranca
    @Transactional
    public DocenteResponse inativar(Long id, DocenteInativacaoRequest request) {
        Docente docente = buscarEntidade(id);
        docente.setMotivoInatividade(request.motivoInatividade().trim());
        docente.inativar();
        credencialSincronizador.alterarStatus(id, false);
        return DocenteResponse.from(docente);
    }

    private void preencher(Docente docente, DocenteRequest request, CentroAcademicoResumo ca) {
        docente.setMatricula(request.matricula().trim());
        docente.setNomeCompleto(request.nomeCompleto().trim());
        docente.setEmail(request.email().trim());
        docente.setTelefone(request.telefone());

        // RN005: vinculado obrigatoriamente a um único CA.
        // Sem validação ativa (nome nulo), mantém o nome já conhecido se o CA não mudou.
        boolean mudouDeCa = !Objects.equals(docente.getCentroAcademicoId(), ca.id());
        docente.setCentroAcademicoId(ca.id());
        if (ca.nome() != null || mudouDeCa) {
            docente.setCentroAcademicoNome(ca.nome());
        }
    }

    private void compensarCredencialSeDesfeito(Long docenteId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    credencialSincronizador.excluirSemFalhar(docenteId);
                }
            }
        });
    }

    private Docente buscarEntidade(Long id) {
        return docenteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Docente não encontrado: " + id));
    }
}
