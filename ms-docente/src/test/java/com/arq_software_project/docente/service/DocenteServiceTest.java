package com.arq_software_project.docente.service;

import com.arq_software_project.docente.client.CentroAcademicoClient.CentroAcademicoResumo;
import com.arq_software_project.docente.client.CentroAcademicoValidador;
import com.arq_software_project.docente.client.CredencialSincronizador;
import com.arq_software_project.docente.dto.DocenteInativacaoRequest;
import com.arq_software_project.docente.dto.DocenteRequest;
import com.arq_software_project.docente.dto.DocenteResponse;
import com.arq_software_project.docente.entity.Docente;
import com.arq_software_project.docente.entity.enums.Perfil;
import com.arq_software_project.docente.entity.enums.StatusCadastro;
import com.arq_software_project.docente.exception.RegraNegocioException;
import com.arq_software_project.docente.exception.ServicoIndisponivelException;
import com.arq_software_project.docente.repository.DocenteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocenteServiceTest {

    private final DocenteRepository repository = mock(DocenteRepository.class);
    private final CredencialSincronizador sincronizador = mock(CredencialSincronizador.class);
    private final CentroAcademicoValidador validador = mock(CentroAcademicoValidador.class);

    private final DocenteService service = new DocenteService(repository, sincronizador, validador);

    @BeforeEach
    void setUp() {
        when(validador.validar(anyLong(), any())).thenAnswer(inv -> new CentroAcademicoResumo(inv.getArgument(0), "CCET"));
        when(repository.saveAndFlush(any(Docente.class))).thenAnswer(inv -> {
            Docente d = inv.getArgument(0);
            ReflectionTestUtils.setField(d, "id", 42L);
            return d;
        });
    }

    @Test
    void cadastroIncluiColaboradorEUsuarioAlemDosPerfisEnviados() {
        DocenteResponse sem = service.cadastrar(request(null, "senha1234"));
        assertEquals(Set.of(Perfil.COLABORADOR, Perfil.USUARIO), sem.perfis());

        DocenteResponse com = service.cadastrar(request(Set.of(Perfil.ADMINISTRADOR), "senha1234"));
        assertEquals(Set.of(Perfil.ADMINISTRADOR, Perfil.COLABORADOR, Perfil.USUARIO), com.perfis());
    }

    @Test
    void cadastroRepassaASenhaAoMsSegurancaENaoAGuarda() {
        DocenteResponse criado = service.cadastrar(request(null, "senha1234"));

        verify(sincronizador).criar(any(Docente.class), eq("senha1234"));
        assertEquals(42L, criado.id());
        assertEquals("CCET", criado.centroAcademicoNome());
    }

    @Test
    void cadastroSemSenhaOuComMatriculaRepetidaEhRecusadoSemChamarOMsSeguranca() {
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(request(null, " ")));

        when(repository.existsByMatriculaIgnoreCase("2026001")).thenReturn(true);
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(request(null, "senha1234")));

        verify(sincronizador, never()).criar(any(), any());
    }

    @Test
    void falhaNoMsSegurancaPropagaParaDesfazerOCadastro() {
        doThrow(new ServicoIndisponivelException("fora do ar", null)).when(sincronizador).criar(any(), any());

        assertThrows(ServicoIndisponivelException.class, () -> service.cadastrar(request(null, "senha1234")));
    }

    @Test
    void edicaoSemPerfisMantemOsAtuaisESemSenhaNaoTrocaASenha() {
        Docente admin = docenteComPerfis(Perfil.ADMINISTRADOR);

        DocenteResponse editado = service.editar(7L, request(null, null));

        assertEquals(Set.of(Perfil.ADMINISTRADOR), editado.perfis());
        verify(sincronizador).atualizar(eq(admin), isNull());
    }

    @Test
    void edicaoComPerfisVaziosEhRecusada() {
        docenteComPerfis(Perfil.ADMINISTRADOR);

        assertThrows(RegraNegocioException.class, () -> service.editar(7L, request(Set.of(), null)));
    }

    @Test
    void inativacaoRegistraMotivoEBloqueiaOLogin() {
        docenteComPerfis(Perfil.USUARIO);

        DocenteResponse inativo = service.inativar(7L, new DocenteInativacaoRequest(" Afastamento "));

        assertEquals(StatusCadastro.INATIVO, inativo.status());
        assertEquals("Afastamento", inativo.motivoInatividade());
        verify(sincronizador).alterarStatus(7L, false);
    }

    private Docente docenteComPerfis(Perfil... perfis) {
        Docente docente = new Docente();
        ReflectionTestUtils.setField(docente, "id", 7L);
        docente.setCentroAcademicoId(1L);
        docente.getPerfis().addAll(Set.of(perfis));
        when(repository.findById(7L)).thenReturn(Optional.of(docente));
        return docente;
    }

    private static DocenteRequest request(Set<Perfil> perfis, String senha) {
        return new DocenteRequest("2026001", "Maria Silva", "maria@ucsal.br", null, senha, perfis, 1L, null);
    }
}
