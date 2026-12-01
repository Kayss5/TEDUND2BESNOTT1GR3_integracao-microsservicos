package ucsal.ms_relatorios.dto.saida;

import ucsal.ms_relatorios.model.entity.enums.DiaSemana;
import ucsal.ms_relatorios.model.entity.enums.StatusCadastro;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

// RF018: dias, horários e disciplinas de interesse cadastrados pelo usuário
public record RelatorioUsuarioResponse(
        String emitidoPor,
        LocalDateTime dataEmissao,
        String semestre,
        Long docenteId,
        String nomeCompleto,
        String matricula,
        List<Dia> dias,
        List<Interesse> disciplinasInteresse) {

    public record Dia(DiaSemana dia, List<Horario> horarios) {
    }

    public record Horario(Long id, LocalTime horarioInicio, LocalTime horarioFim, StatusCadastro status) {
    }

    public record Interesse(Long id, Long disciplinaId, String sigla, String descricao, Integer prioridade) {
    }
}
