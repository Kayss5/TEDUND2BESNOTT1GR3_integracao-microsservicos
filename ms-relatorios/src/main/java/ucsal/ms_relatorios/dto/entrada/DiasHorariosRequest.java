package ucsal.ms_relatorios.dto.entrada;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import ucsal.ms_relatorios.model.entity.enums.StatusCadastro;

import java.util.List;

// RF014: dias e horários cadastrados pelo colaborador no semestre
public record DiasHorariosRequest(
        @NotBlank(message = "O semestre é obrigatório")
        String semestre,
        // Filtro opcional, como o ?status= do monólito
        StatusCadastro status,
        // Para o histórico (opcional)
        String emitidoPor,
        List<Dados.@Valid Horario> horarios,
        List<Dados.@Valid Docente> docentes) {

    public DiasHorariosRequest {
        horarios = Dados.lista(horarios);
        docentes = Dados.lista(docentes);
    }
}
