package com.arq_software_project.docente.client;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

// Cliente do microsserviço dono do Centro Acadêmico (a definir com a equipe).
// Contrato esperado: GET /api/centros-academicos/{id} -> { "id": 1, "nome": "...", ... }
public interface CentroAcademicoClient {

    @GetExchange("/api/centros-academicos/{id}")
    CentroAcademicoResumo buscar(@PathVariable Long id);

    record CentroAcademicoResumo(Long id, String nome) {
    }
}
