package ucsal.ms_relatorios.dto.saida;

import ucsal.ms_relatorios.model.entity.enums.DiaSemana;

import java.time.LocalTime;
import java.util.List;

// RF015: mapa de disponibilidade com base nas informações lançadas pelos usuários
public record MapaDisponibilidadeResponse(String semestre, List<Dia> dias, List<DocenteInteresses> docentes) {

    public record Dia(DiaSemana dia, List<Horario> horarios) {
    }

    public record Horario(LocalTime horarioInicio, LocalTime horarioFim, List<DocenteResumo> docentes) {
    }

    public record DocenteResumo(Long id, String nomeCompleto, String matricula) {
    }

    public record DocenteInteresses(Long id, String nomeCompleto, String matricula,
                                    List<Interesse> disciplinasInteresse) {
    }

    public record Interesse(Long disciplinaId, String sigla, String descricao, Integer prioridade) {
    }
}
