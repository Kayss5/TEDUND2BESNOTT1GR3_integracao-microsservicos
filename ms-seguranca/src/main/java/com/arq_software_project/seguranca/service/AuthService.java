package com.arq_software_project.seguranca.service;

import com.arq_software_project.seguranca.dto.LoginRequest;
import com.arq_software_project.seguranca.dto.LoginResponse;
import com.arq_software_project.seguranca.dto.TrocaSenhaRequest;
import com.arq_software_project.seguranca.dto.UsuarioLogadoResponse;
import com.arq_software_project.seguranca.entity.Credencial;
import com.arq_software_project.seguranca.exception.CredenciaisInvalidasException;
import com.arq_software_project.seguranca.exception.RegraNegocioException;
import com.arq_software_project.seguranca.repository.CredencialRepository;
import com.arq_software_project.seguranca.security.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String CREDENCIAIS_INVALIDAS = "Matrícula ou senha inválida";
    private static final String USUARIO_INATIVO = "Usuário inativo";

    private final CredencialRepository credencialRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    // RF001: login por matrícula e senha; devolve os dados do usuário e o token JWT
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Credencial credencial = credencialRepository.findByMatriculaIgnoreCase(request.matricula().trim())
                .orElseThrow(() -> new CredenciaisInvalidasException(CREDENCIAIS_INVALIDAS));

        if (!passwordEncoder.matches(request.senha(), credencial.getSenhaHash())) {
            throw new CredenciaisInvalidasException(CREDENCIAIS_INVALIDAS);
        }
        // RF006: docente inativo não acessa o sistema
        if (!credencial.isAtivo()) {
            throw new CredenciaisInvalidasException(USUARIO_INATIVO);
        }

        return new LoginResponse(
                credencial.getDocenteId(),
                credencial.getMatricula(),
                credencial.getNomeCompleto(),
                credencial.getEmail(),
                Set.copyOf(credencial.getPerfis()),
                tokenService.gerar(credencial));
    }

    // Dados de quem está logado (id vem do claim "id" do token)
    @Transactional(readOnly = true)
    public UsuarioLogadoResponse usuarioLogado(Long docenteId) {
        Credencial credencial = buscarAtiva(docenteId);
        return new UsuarioLogadoResponse(
                credencial.getDocenteId(),
                credencial.getNomeCompleto(),
                credencial.getEmail(),
                Set.copyOf(credencial.getPerfis()));
    }

    // O próprio usuário troca a senha informando a atual
    @Transactional
    public void trocarSenha(Long docenteId, TrocaSenhaRequest request) {
        Credencial credencial = buscarAtiva(docenteId);
        if (!passwordEncoder.matches(request.senhaAtual(), credencial.getSenhaHash())) {
            throw new RegraNegocioException("Senha atual incorreta");
        }
        credencial.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
    }

    // Token ainda válido de um docente que foi inativado ou removido não acessa mais os próprios dados
    private Credencial buscarAtiva(Long docenteId) {
        Credencial credencial = credencialRepository.findById(docenteId)
                .orElseThrow(() -> new CredenciaisInvalidasException("Usuário não encontrado"));
        if (!credencial.isAtivo()) {
            throw new CredenciaisInvalidasException(USUARIO_INATIVO);
        }
        return credencial;
    }
}
