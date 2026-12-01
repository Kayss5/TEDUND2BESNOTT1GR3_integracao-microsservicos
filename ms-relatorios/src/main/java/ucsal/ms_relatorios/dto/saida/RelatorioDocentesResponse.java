package ucsal.ms_relatorios.dto.saida;

import ucsal.ms_relatorios.model.entity.enums.StatusCadastro;

import java.time.LocalDateTime;
import java.util.List;

public record RelatorioDocentesResponse(
        String emitidoPor,
        LocalDateTime dataEmissao,
        List<Docente> docentes) {

    public record Docente(Long id, String matricula, String nomeCompleto, String email, StatusCadastro status,
                                     String motivoInatividade, String centroAcademico) {

    }
}
