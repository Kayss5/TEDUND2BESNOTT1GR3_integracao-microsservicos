package com.arq_software_project.auditoria_service;

import com.arq_software_project.auditoria_service.dto.AcaoAuditoria;
import com.arq_software_project.auditoria_service.dto.AuditoriaRequest;
import com.arq_software_project.auditoria_service.repository.AuditoriaRepository;
import com.arq_software_project.auditoria_service.service.AuditoriaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceApplicationTests {

    @Mock
    private AuditoriaRepository repository;

    @InjectMocks
    private AuditoriaService service;

    @Test
    void deveRegistrarAuditoriaComDadosNormalizados() {
        AuditoriaRequest request = new AuditoriaRequest(
                " admin@ucsal.br ",
                "ADMINISTRADOR",
                AcaoAuditoria.CADASTRO,
                " Cursos ",
                10L,
                "post",
                "/api/cursos",
                201,
                true
        );

        when(repository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var resposta = service.registrar(request);

        ArgumentCaptor<com.arq_software_project.auditoria_service.model.Auditoria> captor =
                ArgumentCaptor.forClass(com.arq_software_project.auditoria_service.model.Auditoria.class);
        verify(repository).save(captor.capture());

        var salvo = captor.getValue();
        assertEquals("admin@ucsal.br", salvo.getUsuario());
        assertEquals("cursos", salvo.getRecurso());
        assertEquals("POST", salvo.getMetodo());
        assertEquals(AcaoAuditoria.CADASTRO, salvo.getAcao());
        assertEquals("admin@ucsal.br", resposta.usuario());
    }
}
