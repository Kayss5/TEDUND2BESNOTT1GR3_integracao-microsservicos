package com.arq_software_project.docente.client;

import com.arq_software_project.docente.client.CentroAcademicoClient.CentroAcademicoResumo;
import com.arq_software_project.docente.exception.RecursoNaoEncontradoException;
import com.arq_software_project.docente.exception.ServicoIndisponivelException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

// RN005: o docente é vinculado a um único Centro Acadêmico, que pertence a outro microsserviço.
// Ponto de extensão: com ESTRUTURA_URL vazio (serviço ainda não definido pela equipe) o id é aceito sem validar.
@Slf4j
@Component
public class CentroAcademicoValidador {

    private final CentroAcademicoClient cliente;

    public CentroAcademicoValidador(@Value("${app.clients.estrutura-url:}") String url) {
        if (url == null || url.isBlank()) {
            this.cliente = null;
            log.warn("ESTRUTURA_URL não configurada: o Centro Acadêmico do docente não será validado");
        } else {
            this.cliente = ClientsConfig.criar(ClientsConfig.restClientComTokenDoUsuario(url), CentroAcademicoClient.class);
        }
    }

    public boolean habilitado() {
        return cliente != null;
    }

    // Devolve o CA (com o nome, quando validado) ou lança 404 / 503
    public CentroAcademicoResumo validar(Long centroAcademicoId) {
        if (cliente == null) {
            return new CentroAcademicoResumo(centroAcademicoId, null);
        }
        try {
            CentroAcademicoResumo ca = cliente.buscar(centroAcademicoId);
            if (ca == null) {
                throw naoEncontrado(centroAcademicoId);
            }
            return new CentroAcademicoResumo(centroAcademicoId, ca.nome());
        } catch (HttpClientErrorException.NotFound e) {
            throw naoEncontrado(centroAcademicoId);
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException("Não foi possível validar o Centro Acadêmico agora", e);
        }
    }

    private static RecursoNaoEncontradoException naoEncontrado(Long id) {
        return new RecursoNaoEncontradoException("Centro Acadêmico não encontrado: " + id);
    }
}
