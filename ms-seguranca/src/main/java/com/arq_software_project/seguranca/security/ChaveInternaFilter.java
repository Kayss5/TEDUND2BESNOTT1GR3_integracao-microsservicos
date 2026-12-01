package com.arq_software_project.seguranca.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

// Autentica chamadas entre microsserviços em /internal/** pelo cabeçalho X-Internal-Key.
// Chave correta -> usuário técnico com ROLE_SERVICO. Chave ausente ou errada -> segue sem autenticação (401).
public class ChaveInternaFilter extends OncePerRequestFilter {

    public static final String CABECALHO = "X-Internal-Key";
    public static final String PREFIXO = "/internal/";
    public static final String PERFIL_SERVICO = "SERVICO";

    private static final int TAMANHO_MINIMO = 16;

    private final byte[] chave;

    public ChaveInternaFilter(String chave) {
        if (chave == null || chave.length() < TAMANHO_MINIMO) {
            throw new IllegalStateException("INTERNAL_KEY precisa ter pelo menos " + TAMANHO_MINIMO + " caracteres");
        }
        this.chave = chave.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + PREFIXO);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String recebida = request.getHeader(CABECALHO);
        // Comparação em tempo constante para não vazar a chave por diferença de tempo
        if (recebida != null && MessageDigest.isEqual(chave, recebida.getBytes(StandardCharsets.UTF_8))) {
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    "servico-interno", null, List.of(new SimpleGrantedAuthority("ROLE_" + PERFIL_SERVICO))));
            SecurityContextHolder.setContext(contexto);
        }
        chain.doFilter(request, response);
    }
}
