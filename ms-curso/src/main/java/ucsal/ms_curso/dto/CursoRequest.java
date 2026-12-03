package ucsal.ms_curso.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ucsal.ms_curso.model.entity.Turno;

import java.util.List;

// Mesmo contrato do CursoRequest do monolito + centroAcademicoNome (opcional)
public record CursoRequest(

        @NotBlank(message = "A sigla é obrigatória")
        @Size(max = 255)
        String sigla,

        @NotBlank(message = "A descrição é obrigatória")
        @Size(max = 255)
        String descricao,

        // RF004: turnos oferecidos, ex.: ["MATUTINO", "NOTURNO"]
        @NotEmpty(message = "Os turnos oferecidos são obrigatórios")
        List<@NotNull(message = "Turno inválido") Turno> turnos,

        @NotBlank(message = "O coordenador é obrigatório")
        @Size(max = 255)
        String coordenador,

        // RN004: vinculado obrigatoriamente a um unico CA (que mora no ms-instituicao)
        @NotNull(message = "O Centro Acadêmico é obrigatório")
        Long centroAcademicoId,

        // Preenchido pelo API gateway depois de validar o CA no ms-instituicao.
        // Este servico apenas guarda o que chegar (nao chama outros servicos).
        @Size(max = 255)
        String centroAcademicoNome
) {
}
