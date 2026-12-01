package ucsal.ms_relatorios.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ucsal.ms_relatorios.model.entity.enums.TipoRelatorio;

import java.time.LocalDateTime;

// Registro de cada relatório emitido: quem, quando, qual e o conteúdo exato que foi entregue.
// É só inserção e leitura (como o log de auditoria): nunca é alterado.
@Getter
@Setter
@Entity
@Table(name = "relatorio_emitido", indexes = {
        @Index(name = "idx_relatorio_emitido_tipo", columnList = "tipo"),
        @Index(name = "idx_relatorio_emitido_data", columnList = "dataEmissao")
})
public class RelatorioEmitido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private TipoRelatorio tipo;

    @Column(updatable = false)
    private String emitidoPor;

    @Column(updatable = false)
    private String semestre;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dataEmissao;

    // O relatório completo em JSON
    @Column(nullable = false, updatable = false, columnDefinition = "text")
    private String conteudo;
}
