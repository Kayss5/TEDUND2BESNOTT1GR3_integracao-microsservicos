package ucsal.ms_curso.dto;

import ucsal.ms_curso.model.entity.Curso;
import ucsal.ms_curso.model.entity.Status;
import ucsal.ms_curso.model.entity.Turno;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

// Mesmo contrato do CursoResponse do monolito
public record CursoResponse(
        Long id,
        String sigla,
        String descricao,
        List<Turno> turnos,
        String coordenador,
        Long centroAcademicoId,
        String centroAcademicoNome,
        Status status,
        LocalDateTime dataCadastramento
) {

    public static CursoResponse from(Curso curso) {
        return new CursoResponse(
                curso.getId(),
                curso.getSigla(),
                curso.getDescricao(),
                lerTurnos(curso.getTurnos()),
                curso.getCoordenador(),
                curso.getCentroAcademicoId(),
                curso.getCentroAcademicoNome(),
                curso.getStatus(),
                curso.getDataCadastramento()
        );
    }

    // A entidade guarda os turnos como texto ("MATUTINO,NOTURNO").
    // Valores fora do enum sao ignorados para a listagem nao quebrar.
    static List<Turno> lerTurnos(String turnos) {
        if (turnos == null || turnos.isBlank()) {
            return List.of();
        }
        return Arrays.stream(turnos.split(","))
                .map(t -> t.trim().toUpperCase())
                .filter(t -> Arrays.stream(Turno.values()).anyMatch(v -> v.name().equals(t)))
                .map(Turno::valueOf)
                .toList();
    }
}
