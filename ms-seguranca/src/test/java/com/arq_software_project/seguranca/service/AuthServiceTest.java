package com.arq_software_project.seguranca.service;

import com.arq_software_project.seguranca.dto.LoginRequest;
import com.arq_software_project.seguranca.dto.LoginResponse;
import com.arq_software_project.seguranca.dto.TrocaSenhaRequest;
import com.arq_software_project.seguranca.entity.Credencial;
import com.arq_software_project.seguranca.entity.enums.Perfil;
import com.arq_software_project.seguranca.exception.CredenciaisInvalidasException;
import com.arq_software_project.seguranca.exception.RegraNegocioException;
import com.arq_software_project.seguranca.repository.CredencialRepository;
import com.arq_software_project.seguranca.security.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private final CredencialRepository repository = mock(CredencialRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final TokenService tokenService = mock(TokenService.class);

    private final AuthService service = new AuthService(repository, passwordEncoder, tokenService);

    @Test
    void loginComSenhaCorretaDevolveDadosEToken() {
        Credencial maria = credencial(true);
        when(repository.findByMatriculaIgnoreCase("2026001")).thenReturn(Optional.of(maria));
        when(tokenService.gerar(any())).thenReturn("token-gerado");

        LoginResponse resposta = service.login(new LoginRequest(" 2026001 ", "senha1234"));

        assertEquals(7L, resposta.id());
        assertEquals("Maria", resposta.nomeCompleto());
        assertEquals(Set.of(Perfil.USUARIO), resposta.perfis());
        assertEquals("token-gerado", resposta.token());
    }

    @Test
    void loginComSenhaErradaOuMatriculaInexistenteEhRecusadoComMesmaMensagem() {
        when(repository.findByMatriculaIgnoreCase("2026001")).thenReturn(Optional.of(credencial(true)));
        when(repository.findByMatriculaIgnoreCase("999")).thenReturn(Optional.empty());

        var senhaErrada = assertThrows(CredenciaisInvalidasException.class,
                () -> service.login(new LoginRequest("2026001", "errada123")));
        var naoExiste = assertThrows(CredenciaisInvalidasException.class,
                () -> service.login(new LoginRequest("999", "senha1234")));

        // Não revela se a matrícula existe
        assertEquals(senhaErrada.getMessage(), naoExiste.getMessage());
    }

    @Test
    void docenteInativoNaoFazLogin() {
        when(repository.findByMatriculaIgnoreCase("2026001")).thenReturn(Optional.of(credencial(false)));

        var erro = assertThrows(CredenciaisInvalidasException.class,
                () -> service.login(new LoginRequest("2026001", "senha1234")));
        assertEquals("Usuário inativo", erro.getMessage());
    }

    @Test
    void trocaDeSenhaExigeASenhaAtual() {
        Credencial maria = credencial(true);
        when(repository.findById(7L)).thenReturn(Optional.of(maria));

        assertThrows(RegraNegocioException.class,
                () -> service.trocarSenha(7L, new TrocaSenhaRequest("errada123", "novaSenha99")));

        service.trocarSenha(7L, new TrocaSenhaRequest("senha1234", "novaSenha99"));
        assertTrue(passwordEncoder.matches("novaSenha99", maria.getSenhaHash()));
    }

    private Credencial credencial(boolean ativo) {
        Credencial c = new Credencial();
        c.setDocenteId(7L);
        c.setMatricula("2026001");
        c.setEmail("maria@ucsal.br");
        c.setNomeCompleto("Maria");
        c.setSenhaHash(passwordEncoder.encode("senha1234"));
        c.getPerfis().add(Perfil.USUARIO);
        c.setAtivo(ativo);
        return c;
    }
}
