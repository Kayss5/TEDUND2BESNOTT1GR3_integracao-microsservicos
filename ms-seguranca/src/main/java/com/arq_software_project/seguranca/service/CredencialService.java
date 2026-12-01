package com.arq_software_project.seguranca.service;

import com.arq_software_project.seguranca.dto.AtualizacaoCredencialRequest;
import com.arq_software_project.seguranca.dto.CredencialResponse;
import com.arq_software_project.seguranca.dto.NovaCredencialRequest;
import com.arq_software_project.seguranca.entity.Credencial;
import com.arq_software_project.seguranca.entity.enums.Perfil;
import com.arq_software_project.seguranca.exception.RecursoNaoEncontradoException;
import com.arq_software_project.seguranca.exception.RegraNegocioException;
import com.arq_software_project.seguranca.repository.CredencialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

// Mantém as credenciais a pedido do ms-docente (dono do cadastro do docente)
@Service
@RequiredArgsConstructor
public class CredencialService {

    private final CredencialRepository credencialRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public CredencialResponse buscar(Long docenteId) {
        return CredencialResponse.from(buscarEntidade(docenteId));
    }

    @Transactional
    public CredencialResponse criar(NovaCredencialRequest request) {
        if (credencialRepository.existsById(request.docenteId())) {
            throw new RegraNegocioException("Já existe credencial para o docente " + request.docenteId());
        }
        validarUnicidade(request.docenteId(), request.matricula(), request.email());

        Credencial credencial = new Credencial();
        credencial.setDocenteId(request.docenteId());
        preencher(credencial, request.matricula(), request.email(), request.nomeCompleto(), request.perfis());
        // Item 1.3.1: a senha só é gravada como hash BCrypt
        credencial.setSenhaHash(passwordEncoder.encode(request.senha()));
        return CredencialResponse.from(credencialRepository.save(credencial));
    }

    @Transactional
    public CredencialResponse atualizar(Long docenteId, AtualizacaoCredencialRequest request) {
        Credencial credencial = buscarEntidade(docenteId);
        validarUnicidade(docenteId, request.matricula(), request.email());
        preencher(credencial, request.matricula(), request.email(), request.nomeCompleto(), request.perfis());
        // Sem senha no corpo, mantém a atual
        if (request.senha() != null && !request.senha().isBlank()) {
            credencial.setSenhaHash(passwordEncoder.encode(request.senha()));
        }
        return CredencialResponse.from(credencial);
    }

    // RF006: inativar o docente bloqueia o login
    @Transactional
    public CredencialResponse alterarStatus(Long docenteId, boolean ativo) {
        Credencial credencial = buscarEntidade(docenteId);
        credencial.setAtivo(ativo);
        return CredencialResponse.from(credencial);
    }

    // Compensação: o ms-docente desfaz a credencial se o cadastro do docente falhar.
    // Idempotente: excluir o que não existe não é erro.
    @Transactional
    public void excluir(Long docenteId) {
        credencialRepository.findById(docenteId).ifPresent(credencialRepository::delete);
    }

    private void validarUnicidade(Long docenteId, String matricula, String email) {
        if (credencialRepository.existsByMatriculaIgnoreCaseAndDocenteIdNot(matricula.trim(), docenteId)) {
            throw new RegraNegocioException("Já existe uma credencial com a matrícula " + matricula.trim());
        }
        if (credencialRepository.existsByEmailIgnoreCaseAndDocenteIdNot(email.trim(), docenteId)) {
            throw new RegraNegocioException("Já existe uma credencial com o e-mail " + email.trim());
        }
    }

    private void preencher(Credencial credencial, String matricula, String email, String nome, Set<Perfil> perfis) {
        credencial.setMatricula(matricula.trim());
        credencial.setEmail(email.trim());
        credencial.setNomeCompleto(nome.trim());
        credencial.getPerfis().clear();
        credencial.getPerfis().addAll(perfis);
    }

    private Credencial buscarEntidade(Long docenteId) {
        return credencialRepository.findById(docenteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Credencial não encontrada: " + docenteId));
    }
}
