package ucsal.ms_relatorios.model.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import ucsal.ms_relatorios.dto.saida.RelatorioEmitidoResponse;
import ucsal.ms_relatorios.exception.RecursoNaoEncontradoException;
import ucsal.ms_relatorios.model.entity.RelatorioEmitido;
import ucsal.ms_relatorios.model.entity.enums.TipoRelatorio;
import ucsal.ms_relatorios.model.repository.RelatorioEmitidoRepository;

import java.time.LocalDateTime;
import java.util.List;

// Guarda no banco deste serviço cada relatório emitido
@Service
public class HistoricoService {

    private static final Logger log = LoggerFactory.getLogger(HistoricoService.class);

    private final RelatorioEmitidoRepository repository;
    private final JsonMapper jsonMapper;

    public HistoricoService(RelatorioEmitidoRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    // Falha ao gravar o histórico nunca impede a entrega do relatório.
    // Sem @Transactional aqui de propósito: o save() já roda na própria transação, e um erro nele
    // não pode marcar uma transação externa para rollback (o catch abaixo não adiantaria).
    public void registrar(TipoRelatorio tipo, String emitidoPor, String semestre, Object relatorio) {
        try {
            RelatorioEmitido registro = new RelatorioEmitido();
            registro.setTipo(tipo);
            registro.setEmitidoPor(emitidoPor);
            registro.setSemestre(semestre == null ? null : semestre.trim());
            registro.setDataEmissao(LocalDateTime.now());
            registro.setConteudo(jsonMapper.writeValueAsString(relatorio));
            repository.save(registro);
        } catch (RuntimeException erro) {
            log.warn("Não foi possível gravar o histórico do relatório {}", tipo, erro);
        }
    }

    @Transactional(readOnly = true)
    public List<RelatorioEmitidoResponse> listar(TipoRelatorio tipo) {
        List<RelatorioEmitido> registros = tipo == null
                ? repository.findAllByOrderByDataEmissaoDesc()
                : repository.findAllByTipoOrderByDataEmissaoDesc(tipo);
        return registros.stream()
                .map(r -> new RelatorioEmitidoResponse(r.getId(), r.getTipo(), r.getEmitidoPor(),
                        r.getSemestre(), r.getDataEmissao(), null))
                .toList();
    }

    @Transactional(readOnly = true)
    public RelatorioEmitidoResponse buscarPorId(Long id) {
        RelatorioEmitido r = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Relatório emitido não encontrado: " + id));
        return new RelatorioEmitidoResponse(r.getId(), r.getTipo(), r.getEmitidoPor(), r.getSemestre(),
                r.getDataEmissao(), jsonMapper.readTree(r.getConteudo()));
    }
}
