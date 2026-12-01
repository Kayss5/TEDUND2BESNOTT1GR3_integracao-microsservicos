package ucsal.ms_mapa_final.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ucsal.ms_mapa_final.model.entity.enums.DiaSemana;

import java.time.LocalTime;

// Corpo enviado pelo API Gateway (orquestrador).
// O front manda só { diaHorarioUsuarioId, disciplinaId }, como no monólito. O gateway busca a
// disponibilidade, o docente e a disciplina nos serviços donos, valida (regra 8.1.1: tudo ATIVO)
// e só então chama este serviço com os ids e os dados de exibição já preenchidos.
public record MapaFinalRequest(
        @NotNull(message = "A disponibilidade do docente é obrigatória")
        Long diaHorarioUsuarioId,

        @NotNull(message = "A disciplina é obrigatória")
        Long disciplinaId,

        @NotNull(message = "O docente é obrigatório")
        Long docenteId,

        // Docente, semestre, dia e hora vêm da disponibilidade
        @NotBlank(message = "O semestre é obrigatório")
        String semestre,

        @NotNull(message = "O dia é obrigatório")
        DiaSemana dia,

        @NotNull(message = "O horário de início é obrigatório")
        LocalTime horarioInicio,

        @NotNull(message = "O horário de fim é obrigatório")
        LocalTime horarioFim,

        // Dados de exibição (cópia)
        String docenteNome,
        String matricula,
        String disciplinaSigla,
        String disciplinaDescricao
) {
}
