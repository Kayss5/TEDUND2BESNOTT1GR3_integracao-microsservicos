package com.arq_software_project.seguranca.controller;

import com.arq_software_project.seguranca.dto.LoginRequest;
import com.arq_software_project.seguranca.dto.LoginResponse;
import com.arq_software_project.seguranca.dto.TrocaSenhaRequest;
import com.arq_software_project.seguranca.dto.UsuarioLogadoResponse;
import com.arq_software_project.seguranca.security.TokenService;
import com.arq_software_project.seguranca.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // RF001: login com { matricula, senha } -> { id, matricula, nomeCompleto, email, perfis, token }
    @PostMapping("/login")
    public LoginResponse login(@RequestBody @Valid LoginRequest request) {
        return authService.login(request);
    }

    // Dados de quem está logado, para o front montar os menus por perfil
    @GetMapping("/me")
    public UsuarioLogadoResponse me(@AuthenticationPrincipal Jwt jwt) {
        return authService.usuarioLogado(docenteId(jwt));
    }

    @PatchMapping("/senha")
    public ResponseEntity<Void> trocarSenha(@AuthenticationPrincipal Jwt jwt,
                                            @RequestBody @Valid TrocaSenhaRequest request) {
        authService.trocarSenha(docenteId(jwt), request);
        return ResponseEntity.noContent().build();
    }

    private static Long docenteId(Jwt jwt) {
        Number id = jwt.getClaim(TokenService.CLAIM_ID);
        return id.longValue();
    }
}
