package ucsal.ms_relatorios.dto.entrada;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotNull;
import ucsal.ms_relatorios.model.entity.enums.DiaSemana;
import ucsal.ms_relatorios.model.entity.enums.StatusCadastro;

import java.time.LocalTime;
import java.util.List;

// Registros "crus" que o API Gateway busca nos serviços donos e envia para cá.
// As ligações entre eles são feitas só por id (não há chave estrangeira entre serviços):
// este serviço faz em memória o que no monólito era um JOIN no banco.
public final class Dados {

    private Dados() {
    }

    // ms-instituicao: GET /api/ies
    public record Ies(
            @NotNull(message = "O id da IES é obrigatório") Long id,
            String sigla, String nome, StatusCadastro status) {
    }

    // ms-instituicao: GET /api/centros-academicos
    public record CentroAcademico(
            @NotNull(message = "O id do Centro Acadêmico é obrigatório") Long id,
            String nome, StatusCadastro status, Long iesId) {
    }

    // ms-curso: GET /api/cursos
    public record Curso(
            @NotNull(message = "O id do curso é obrigatório") Long id,
            String sigla, String descricao, StatusCadastro status, Long centroAcademicoId) {
    }

    // ms-curso: GET /api/disciplinas
    public record Disciplina(
            @NotNull(message = "O id da disciplina é obrigatório") Long id,
            String sigla, String descricao) {
    }

    // ms de docente: GET /api/docentes
    public record Docente(
            @NotNull(message = "O id do docente é obrigatório") Long id,
            String matricula, String nomeCompleto, String email, StatusCadastro status,
            String motivoInatividade, Long centroAcademicoId) {
    }

    // Horários do colaborador (ms-grade-horarios) ou do usuário (ms-disponibilidade).
    // A grade identifica quem cadastrou como "cadastradoPorId"; a disponibilidade, como "docenteId".
    public record Horario(
            @NotNull(message = "O id do horário é obrigatório") Long id,
            @JsonAlias("cadastradoPorId")
            @NotNull(message = "O docente do horário é obrigatório") Long docenteId,
            String semestre,
            @NotNull(message = "O dia é obrigatório") DiaSemana dia,
            @NotNull(message = "O horário de início é obrigatório") LocalTime horarioInicio,
            @NotNull(message = "O horário de fim é obrigatório") LocalTime horarioFim,
            StatusCadastro status) {
    }

    // ms de disponibilidade: interesses do docente em disciplinas
    public record Interesse(
            Long id,
            @NotNull(message = "O docente do interesse é obrigatório") Long docenteId,
            @NotNull(message = "A disciplina do interesse é obrigatória") Long disciplinaId,
            String semestre,
            @NotNull(message = "A prioridade é obrigatória") Integer prioridade) {
    }

    // Listas ausentes no JSON viram listas vazias
    static <T> List<T> lista(List<T> valores) {
        return valores == null ? List.of() : valores;
    }
}
