package ucsal.ms_relatorios.dto.saida;

import ucsal.ms_relatorios.model.entity.enums.StatusCadastro;

import java.time.LocalDateTime;
import java.util.List;

public record RelatorioEstruturaResponse(
    String emitidoPor,
    LocalDateTime dataEmissao,
    List<Ies> instituicoes) {

        public record Ies(Long id, String sigla, String nome, StatusCadastro status,
                          List<CentroAcademico> centrosAcademicos) {
        }

        public record CentroAcademico(Long id, String nome, StatusCadastro status,
                                      List<Curso> cursos) {
        }

        public record Curso(Long id, String sigla, String descricao, StatusCadastro status) {
        }
}
