package ucsal.ms_relatorios.dto.saida;

import ucsal.ms_relatorios.model.entity.enums.DiaSemana;
import ucsal.ms_relatorios.model.entity.enums.StatusCadastro;

import java.time.LocalTime;
import java.util.List;

// RF014: relatório de dias e horários cadastrados pelo colaborador
public record RelatorioDiasHorariosResponse(String semestre, List<Dia> dias) {

    public record Dia(DiaSemana dia, List<Horario> horarios) {
    }

    public record Horario(Long id, LocalTime horarioInicio, LocalTime horarioFim,
                          StatusCadastro status, String cadastradoPor) {
    }
}
