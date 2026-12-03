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
// Com ESTRUTURA_URL vazio (padrão no repositório integrado, por causa da regra de orquestração) quem valida
// o CA é o API Gateway, que também envia o nome em "centroAcademicoNome"; aqui só se guarda o que chegou.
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

    // Devolve o CA (com o nome, quando validado) ou lança 404 / 503.
    // nomeInformado: nome enviado pelo gateway, usado quando a validação direta está desligada.
    public CentroAcademicoResumo validar(Long centroAcademicoId, String nomeInformado) {
        if (cliente == null) {
            return new CentroAcademicoResumo(centroAcademicoId, nomeInformado);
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
