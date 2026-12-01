package ucsal.ms_mapa_final;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ucsal.ms_mapa_final.dto.MapaFinalRequest;
import ucsal.ms_mapa_final.dto.MapaFinalResponse;
import ucsal.ms_mapa_final.exception.RecursoNaoEncontradoException;
import ucsal.ms_mapa_final.exception.RegraNegocioException;
import ucsal.ms_mapa_final.model.entity.enums.DiaSemana;
import ucsal.ms_mapa_final.model.entity.enums.StatusCadastro;
import ucsal.ms_mapa_final.model.service.MapaFinalService;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MapaFinalServiceTest {

    @Autowired
    private MapaFinalService service;

    @Test
    void cadastraGuardandoIdsEDadosDeExibicao() {
        MapaFinalResponse criado = service.cadastrar(request(10L, 1L, "Ana", DiaSemana.SEGUNDA, 19));

        assertNotNull(criado.id());
        assertEquals(StatusCadastro.ATIVO, criado.status());
        assertEquals(10L, criado.diaHorarioUsuarioId());
        assertEquals(1L, criado.docenteId());
        assertEquals("Ana", criado.docenteNome());
        assertEquals("ESW", criado.disciplinaSigla());
        assertNotNull(criado.dataGeracao());
    }

    @Test
    void naoPermiteOcuparOMesmoHorarioDuasVezes() {
        service.cadastrar(request(10L, 1L, "Ana", DiaSemana.SEGUNDA, 19));

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> service.cadastrar(request(10L, 1L, "Ana", DiaSemana.SEGUNDA, 19)));
        assertEquals("Esse horário do docente já está ocupado no Mapa Final", erro.getMessage());
    }

    @Test
    void inativarLiberaOHorarioEReativarBloqueiaSeJaFoiOcupado() {
        MapaFinalResponse primeiro = service.cadastrar(request(10L, 1L, "Ana", DiaSemana.SEGUNDA, 19));
        service.inativar(primeiro.id());

        // Com o primeiro inativo, o horário pode ser usado de novo
        service.cadastrar(request(10L, 1L, "Ana", DiaSemana.SEGUNDA, 19));

        assertThrows(RegraNegocioException.class, () -> service.ativar(primeiro.id()));
    }

    @Test
    void editarNaoPodeMoverParaHorarioOcupadoPorOutroRegistro() {
        service.cadastrar(request(10L, 1L, "Ana", DiaSemana.SEGUNDA, 19));
        MapaFinalResponse outro = service.cadastrar(request(11L, 1L, "Ana", DiaSemana.TERCA, 19));

        assertThrows(RegraNegocioException.class,
                () -> service.editar(outro.id(), request(10L, 1L, "Ana", DiaSemana.SEGUNDA, 19)));
        // Editar mantendo o próprio horário é permitido
        assertDoesNotThrow(() -> service.editar(outro.id(), request(11L, 1L, "Ana", DiaSemana.TERCA, 19)));
    }

    @Test
    void listaDoSemestreOrdenadaPorDiaHorarioEDocente() {
        service.cadastrar(request(1L, 2L, "Bruno", DiaSemana.TERCA, 19));
        service.cadastrar(request(2L, 2L, "Bruno", DiaSemana.SEGUNDA, 21));
        service.cadastrar(request(3L, 1L, "Ana", DiaSemana.SEGUNDA, 21));
        service.cadastrar(request(4L, 1L, "Ana", DiaSemana.SEGUNDA, 19));

        List<MapaFinalResponse> lista = service.listar(" 2027.1 ", null);

        assertEquals(List.of(4L, 3L, 2L, 1L), lista.stream().map(MapaFinalResponse::diaHorarioUsuarioId).toList());
        assertTrue(service.listar("2026.2", null).isEmpty());
    }

    @Test
    void filtraPorStatus() {
        MapaFinalResponse a = service.cadastrar(request(1L, 1L, "Ana", DiaSemana.SEGUNDA, 19));
        service.cadastrar(request(2L, 1L, "Ana", DiaSemana.TERCA, 19));
        service.inativar(a.id());

        assertEquals(1, service.listar("2027.1", StatusCadastro.ATIVO).size());
        assertEquals(1, service.listar("2027.1", StatusCadastro.INATIVO).size());
        assertEquals(2, service.listar("2027.1", null).size());
    }

    @Test
    void recusaHorarioDeFimAntesDoInicio() {
        MapaFinalRequest invertido = new MapaFinalRequest(1L, 5L, 1L, "2027.1", DiaSemana.SEGUNDA,
                LocalTime.of(21, 0), LocalTime.of(19, 0), "Ana", "M1", "ESW", "Eng. de Software");

        assertThrows(RegraNegocioException.class, () -> service.cadastrar(invertido));
    }

    @Test
    void idInexistenteResponde404() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.inativar(999L));
    }

    private static MapaFinalRequest request(Long diaHorarioUsuarioId, Long docenteId, String docenteNome,
                                            DiaSemana dia, int hora) {
        return new MapaFinalRequest(diaHorarioUsuarioId, 5L, docenteId, "2027.1", dia,
                LocalTime.of(hora, 0), LocalTime.of(hora + 2, 0),
                docenteNome, "M" + docenteId, "ESW", "Engenharia de Software");
    }
}
