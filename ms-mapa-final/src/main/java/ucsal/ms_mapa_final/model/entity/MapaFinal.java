package ucsal.ms_mapa_final.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import ucsal.ms_mapa_final.model.entity.enums.DiaSemana;

import java.time.LocalDate;
import java.time.LocalTime;

// Item 8: vínculo docente + disciplina + dia/hora no semestre.
// No monólito eram três @ManyToOne (Docente, Disciplina, DiaHorarioUsuario). Aqui essas entidades
// moram em outros microsserviços: guardamos só os ids (sem chave estrangeira) e uma cópia dos dados
// de exibição, que o API Gateway envia depois de validar as referências.
@Getter
@Setter
@Entity
@Table(name = "mapa_final", indexes = {
        @Index(name = "idx_mapa_final_semestre", columnList = "semestre"),
        @Index(name = "idx_mapa_final_dia_horario_usuario", columnList = "diaHorarioUsuarioId")
})
public class MapaFinal extends EntidadeBase {

    @Column(nullable = false)
    private String semestre;

    private LocalDate dataGeracao;

    // Referências a outros serviços: apenas o id
    @Column(nullable = false)
    private Long diaHorarioUsuarioId;   // ms de disponibilidade

    @Column(nullable = false)
    private Long docenteId;             // ms de docente

    @Column(nullable = false)
    private Long disciplinaId;          // ms-curso

    // Cópia dos dados da disponibilidade
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiaSemana dia;

    @Column(nullable = false)
    private LocalTime horarioInicio;

    @Column(nullable = false)
    private LocalTime horarioFim;

    // Cópia dos dados de exibição do docente e da disciplina
    private String docenteNome;
    private String matricula;
    private String disciplinaSigla;
    private String disciplinaDescricao;
}
