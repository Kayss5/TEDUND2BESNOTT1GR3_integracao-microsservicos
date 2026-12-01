package disponibilidade.dto;

public record InteresseDisciplinaResponse(
        Long id,
        Long disciplinaId,
        String disciplinaSigla,
        String disciplinaDescricao,
        Integer prioridade,
        String semestre,
        Long docenteId
) {
}
