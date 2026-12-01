package ucsal.ms_relatorios.model.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ucsal.ms_relatorios.model.entity.RelatorioEmitido;
import ucsal.ms_relatorios.model.entity.enums.TipoRelatorio;

import java.util.List;

public interface RelatorioEmitidoRepository extends JpaRepository<RelatorioEmitido, Long> {

    List<RelatorioEmitido> findAllByOrderByDataEmissaoDesc();

    List<RelatorioEmitido> findAllByTipoOrderByDataEmissaoDesc(TipoRelatorio tipo);
}
