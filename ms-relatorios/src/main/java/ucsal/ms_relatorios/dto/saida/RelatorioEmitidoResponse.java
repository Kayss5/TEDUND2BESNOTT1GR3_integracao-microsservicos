package ucsal.ms_relatorios.dto.saida;

import tools.jackson.databind.JsonNode;
import ucsal.ms_relatorios.model.entity.enums.TipoRelatorio;

import java.time.LocalDateTime;

// Item do histórico. Na listagem o conteúdo vem nulo; no detalhe (/{id}) vem o relatório completo.
public record RelatorioEmitidoResponse(
        Long id,
        TipoRelatorio tipo,
        String emitidoPor,
        String semestre,
        LocalDateTime dataEmissao,
        JsonNode conteudo) {
}
