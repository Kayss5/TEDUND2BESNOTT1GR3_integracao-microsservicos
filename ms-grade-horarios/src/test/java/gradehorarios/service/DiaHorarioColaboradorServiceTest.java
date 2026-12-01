package gradehorarios.service;

import gradehorarios.dto.DiaHorarioColaboradorRequest;
import gradehorarios.dto.DiaHorarioColaboradorResponse;
import gradehorarios.entity.DiaHorarioColaborador;
import gradehorarios.enums.DiaSemana;
import gradehorarios.enums.Status;
import gradehorarios.repository.DiaHorarioColaboradorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DiaHorarioColaboradorServiceTest {

    private final DiaHorarioColaboradorRepository repository = mock(DiaHorarioColaboradorRepository.class);
    private final DiaHorarioColaboradorService service = new DiaHorarioColaboradorService(repository);

    @Test
    void cadastraHorarioComOColaboradorInformadoPeloGateway() {
        when(repository.saveAndFlush(any(DiaHorarioColaborador.class))).thenAnswer(inv -> inv.getArgument(0));

        DiaHorarioColaboradorResponse criado = service.cadastrar(request("19:00", "20:40", " 2027.1 "));

        assertEquals(DiaSemana.SEGUNDA, criado.dia());
        assertEquals("2027.1", criado.semestre());
        assertEquals(Status.ATIVO, criado.status());
        assertEquals(1L, criado.cadastradoPorId());
        assertEquals("Coordenador", criado.cadastradoPorNome());
    }

    @Test
    void recusaInicioDepoisDoFim() {
        ResponseStatusException erro = assertThrows(ResponseStatusException.class,
                () -> service.cadastrar(request("21:00", "19:00", "2027.1")));
        assertEquals(HttpStatus.CONFLICT, erro.getStatusCode());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void inativarHorarioInexistenteDevolve404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException erro = assertThrows(ResponseStatusException.class, () -> service.inativar(99L));
        assertEquals(HttpStatus.NOT_FOUND, erro.getStatusCode());
    }

    @Test
    void inativarDiaDesativaTodosOsHorariosDoDia() {
        DiaHorarioColaborador h1 = horario("20:50");
        DiaHorarioColaborador h2 = horario("19:00");
        when(repository.findAllBySemestreAndDiaAndStatus("2027.1", DiaSemana.TERCA, Status.ATIVO))
                .thenReturn(List.of(h1, h2));

        List<DiaHorarioColaboradorResponse> inativados = service.inativarDia(" 2027.1 ", DiaSemana.TERCA);

        assertEquals(2, inativados.size());
        assertEquals(LocalTime.parse("19:00"), inativados.get(0).horarioInicio());
        assertEquals(Status.INATIVO, h1.getStatus());
        assertEquals(Status.INATIVO, h2.getStatus());
    }

    @Test
    void listaOrdenadaDeSegundaASabadoEPorHorario() {
        DiaHorarioColaborador sabado = horario("08:00");
        sabado.setDia(DiaSemana.SABADO);
        DiaHorarioColaborador tercaTarde = horario("14:00");
        DiaHorarioColaborador tercaManha = horario("07:00");
        when(repository.buscar("2027.1", null, null)).thenReturn(List.of(sabado, tercaTarde, tercaManha));

        List<DiaHorarioColaboradorResponse> lista = service.listar("2027.1", null, null);

        assertEquals(LocalTime.parse("07:00"), lista.get(0).horarioInicio());
        assertEquals(LocalTime.parse("14:00"), lista.get(1).horarioInicio());
        assertEquals(DiaSemana.SABADO, lista.get(2).dia());
    }

    private static DiaHorarioColaboradorRequest request(String inicio, String fim, String semestre) {
        return new DiaHorarioColaboradorRequest(DiaSemana.SEGUNDA,
                LocalTime.parse(inicio), LocalTime.parse(fim), semestre, 1L, "Coordenador");
    }

    private static DiaHorarioColaborador horario(String inicio) {
        DiaHorarioColaborador horario = new DiaHorarioColaborador();
        horario.setDia(DiaSemana.TERCA);
        horario.setHorarioInicio(LocalTime.parse(inicio));
        horario.setHorarioFim(LocalTime.parse(inicio).plusMinutes(100));
        horario.setSemestre("2027.1");
        horario.setCadastradoPorId(1L);
        horario.setCadastradoPorNome("Coordenador");
        return horario;
    }
}
