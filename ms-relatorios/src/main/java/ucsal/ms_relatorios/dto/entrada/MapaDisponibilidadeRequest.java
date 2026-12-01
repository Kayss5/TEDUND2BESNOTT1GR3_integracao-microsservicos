package ucsal.ms_relatorios.dto.entrada;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

// RF015: mapa de disponibilidade a partir das disponibilidades e interesses lançados pelos usuários
public record MapaDisponibilidadeRequest(
        @NotBlank(message = "O semestre é obrigatório")
        String semestre,
        // Para o histórico (opcional)
        String emitidoPor,
        List<Dados.@Valid Horario> disponibilidades,
        List<Dados.@Valid Interesse> interesses,
        List<Dados.@Valid Docente> docentes,
        List<Dados.@Valid Disciplina> disciplinas) {

    public MapaDisponibilidadeRequest {
        disponibilidades = Dados.lista(disponibilidades);
        interesses = Dados.lista(interesses);
        docentes = Dados.lista(docentes);
        disciplinas = Dados.lista(disciplinas);
    }
}
