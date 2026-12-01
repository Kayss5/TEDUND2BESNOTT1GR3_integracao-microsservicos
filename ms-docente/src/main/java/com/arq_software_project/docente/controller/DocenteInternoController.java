package com.arq_software_project.docente.controller;

import com.arq_software_project.docente.dto.DocenteResumoResponse;
import com.arq_software_project.docente.service.DocenteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Para outros microsserviços sem usuário logado (ex.: o Mapa Final checar se o docente está ATIVO).
// Exige o cabeçalho X-Internal-Key e não deve ser exposto pelo gateway.
@RestController
@RequestMapping("/internal/docentes")
@RequiredArgsConstructor
public class DocenteInternoController {

    private final DocenteService service;

    @GetMapping("/{id}/resumo")
    public DocenteResumoResponse resumo(@PathVariable Long id) {
        return service.buscarResumo(id);
    }
}
