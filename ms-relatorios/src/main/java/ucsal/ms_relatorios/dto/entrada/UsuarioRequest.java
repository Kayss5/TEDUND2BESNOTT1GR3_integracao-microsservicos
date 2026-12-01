package ucsal.ms_relatorios.dto.entrada;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

// RF018: o usuário logado emite o relatório dos próprios dias, horários e disciplinas de interesse
public record UsuarioRequest(
        @NotBlank(message = "Quem emitiu o relatório é obrigatório")
        String emitidoPor,
        @NotBlank(message = "O semestre é obrigatório")
        String semestre,
        // O docente logado (o gateway descobre pelo token)
        @NotNull(message = "O docente é obrigatório")
        @Valid
        Dados.Docente docente,
        List<Dados.@Valid Horario> disponibilidades,
        List<Dados.@Valid Interesse> interesses,
        List<Dados.@Valid Disciplina> disciplinas) {

    public UsuarioRequest {
        disponibilidades = Dados.lista(disponibilidades);
        interesses = Dados.lista(interesses);
        disciplinas = Dados.lista(disciplinas);
    }
}
