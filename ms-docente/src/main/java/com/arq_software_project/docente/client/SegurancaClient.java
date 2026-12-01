package com.arq_software_project.docente.client;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PatchExchange;
import org.springframework.web.service.annotation.PostExchange;
import org.springframework.web.service.annotation.PutExchange;

// Cliente HTTP declarativo da API interna do ms-seguranca (implementação gerada pelo Spring)
@HttpExchange("/internal/credenciais")
public interface SegurancaClient {

    @GetExchange("/{docenteId}")
    CredencialDtos.Credencial buscar(@PathVariable Long docenteId);

    @PostExchange
    void criar(@RequestBody CredencialDtos.NovaCredencial request);

    @PutExchange("/{docenteId}")
    void atualizar(@PathVariable Long docenteId, @RequestBody CredencialDtos.AtualizacaoCredencial request);

    @PatchExchange("/{docenteId}/status")
    void alterarStatus(@PathVariable Long docenteId, @RequestBody CredencialDtos.StatusCredencial request);

    @DeleteExchange("/{docenteId}")
    void excluir(@PathVariable Long docenteId);
}
