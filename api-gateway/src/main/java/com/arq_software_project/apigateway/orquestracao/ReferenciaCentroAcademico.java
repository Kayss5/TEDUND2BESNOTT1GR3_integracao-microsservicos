package com.arq_software_project.apigateway.orquestracao;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.Map;

/**
 * Curso e docente guardam só o id do Centro Acadêmico, que mora no ms-instituicao (sem chave
 * estrangeira entre serviços). Antes de gravar, o gateway confere se o CA existe e envia o nome
 * junto, em "centroAcademicoNome", para o serviço guardar a cópia que aparece nas listagens.
 */
@Component
class ReferenciaCentroAcademico {

    static final String MS_INSTITUICAO = "ms-instituicao";

    private final ServicosClient servicos;

    ReferenciaCentroAcademico(ServicosClient servicos) {
        this.servicos = servicos;
    }

    /**
     * Devolve o corpo com "centroAcademicoNome" preenchido. Sem "centroAcademicoId" válido, devolve o
     * corpo como veio: o serviço de destino responde 400 com todos os campos inválidos de uma vez.
     */
    Mono<Map<String, Object>> completar(Map<String, Object> entrada, String token) {
        Map<String, Object> corpo = Requisicoes.copia(entrada);
        corpo.remove("centroAcademicoNome"); // nunca confia no nome vindo do front
        Long centroAcademicoId = ServicosClient.paraLong(corpo.get("centroAcademicoId"));
        if (centroAcademicoId == null) {
            return Mono.just(corpo);
        }
        URI uri = ServicosClient.uri("http://" + MS_INSTITUICAO + "/api/centros-academicos/" + centroAcademicoId);
        return servicos.buscarObjeto(uri, token, MS_INSTITUICAO, "Centro Acadêmico não encontrado: " + centroAcademicoId)
                .map(ca -> {
                    corpo.put("centroAcademicoNome", ca.get("nome"));
                    return corpo;
                });
    }
}
