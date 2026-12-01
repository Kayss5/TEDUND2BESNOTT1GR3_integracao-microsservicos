package com.arq_software_project.docente.client;

import com.arq_software_project.docente.entity.Docente;
import com.arq_software_project.docente.exception.RegraNegocioException;
import com.arq_software_project.docente.exception.ServicoIndisponivelException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.Set;

// Mantém a credencial do docente no ms-seguranca e traduz as falhas HTTP para as exceções deste serviço:
// - 4xx de regra (ex.: 409 matrícula repetida) -> RegraNegocioException (409)
// - fora do ar, timeout, 5xx ou chave interna errada -> ServicoIndisponivelException (503)
@Slf4j
@Component
@RequiredArgsConstructor
public class CredencialSincronizador {

    private static final String SERVICO = "ms-seguranca";

    private final SegurancaClient cliente;

    public void criar(Docente docente, String senha) {
        executar(() -> cliente.criar(new CredencialDtos.NovaCredencial(
                docente.getId(), docente.getMatricula(), docente.getEmail(), docente.getNomeCompleto(),
                senha, Set.copyOf(docente.getPerfis()))));
    }

    // senha nula ou vazia mantém a senha atual
    public void atualizar(Docente docente, String senha) {
        String novaSenha = senha == null || senha.isBlank() ? null : senha;
        executar(() -> cliente.atualizar(docente.getId(), new CredencialDtos.AtualizacaoCredencial(
                docente.getMatricula(), docente.getEmail(), docente.getNomeCompleto(),
                novaSenha, Set.copyOf(docente.getPerfis()))));
    }

    public void alterarStatus(Long docenteId, boolean ativo) {
        executar(() -> cliente.alterarStatus(docenteId, new CredencialDtos.StatusCredencial(ativo)));
    }

    public boolean existe(Long docenteId) {
        try {
            cliente.buscar(docenteId);
            return true;
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        } catch (RestClientException e) {
            throw traduzir(e);
        }
    }

    // Compensação (Saga): desfaz a credencial quando o cadastro do docente não foi confirmado.
    // Nunca lança exceção: a transação já terminou e o erro original é o que importa para o usuário.
    public void excluirSemFalhar(Long docenteId) {
        try {
            cliente.excluir(docenteId);
            log.info("Compensação: credencial do docente {} removida do {}", docenteId, SERVICO);
        } catch (RestClientException e) {
            log.error("Compensação falhou: a credencial do docente {} pode ter ficado sem docente no {}",
                    docenteId, SERVICO, e);
        }
    }

    private void executar(Runnable chamada) {
        try {
            chamada.run();
        } catch (RestClientException e) {
            throw traduzir(e);
        }
    }

    private RuntimeException traduzir(RestClientException e) {
        if (e instanceof HttpClientErrorException erro
                && erro.getStatusCode() != HttpStatus.UNAUTHORIZED
                && erro.getStatusCode() != HttpStatus.FORBIDDEN) {
            return new RegraNegocioException(detalhe(erro));
        }
        if (e instanceof HttpClientErrorException) {
            log.error("O {} recusou a chave interna: confira INTERNAL_KEY nos dois serviços", SERVICO);
        }
        return new ServicoIndisponivelException("Serviço de segurança indisponível. Tente novamente em instantes.", e);
    }

    private static String detalhe(HttpClientErrorException erro) {
        try {
            ProblemDetail problema = erro.getResponseBodyAs(ProblemDetail.class);
            if (problema != null && problema.getDetail() != null) {
                return problema.getDetail();
            }
        } catch (RuntimeException ignorada) {
            // corpo fora do formato ProblemDetail
        }
        return "O " + SERVICO + " recusou a operação (" + erro.getStatusCode().value() + ")";
    }
}
