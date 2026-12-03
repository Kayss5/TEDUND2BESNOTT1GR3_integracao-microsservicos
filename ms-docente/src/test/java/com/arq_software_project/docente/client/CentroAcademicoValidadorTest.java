package com.arq_software_project.docente.client;

import com.arq_software_project.docente.client.CentroAcademicoClient.CentroAcademicoResumo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Sem ESTRUTURA_URL o CA é validado pelo API Gateway, que envia o nome junto
class CentroAcademicoValidadorTest {

    @Test
    void semValidacaoDiretaUsaONomeEnviadoPeloGateway() {
        CentroAcademicoValidador validador = new CentroAcademicoValidador("");

        assertFalse(validador.habilitado());
        CentroAcademicoResumo ca = validador.validar(7L, "CCET");
        assertEquals(7L, ca.id());
        assertEquals("CCET", ca.nome());
    }

    @Test
    void semNomeEnviadoGuardaSoOId() {
        CentroAcademicoResumo ca = new CentroAcademicoValidador(null).validar(7L, null);
        assertEquals(7L, ca.id());
        assertNull(ca.nome());
    }
}
