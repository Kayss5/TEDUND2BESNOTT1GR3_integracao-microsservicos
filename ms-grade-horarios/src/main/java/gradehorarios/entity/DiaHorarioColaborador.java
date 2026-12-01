package gradehorarios.entity;

import gradehorarios.enums.DiaSemana;
import gradehorarios.enums.Status;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "dia_horario_colaborador")
public class DiaHorarioColaborador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiaSemana dia;

    @Column(nullable = false)
    private LocalTime horarioInicio;

    @Column(nullable = false)
    private LocalTime horarioFim;

    @Column(nullable = false)
    private String semestre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ATIVO;

    @Column(nullable = false)
    private Long cadastradoPorId;

    @Column(nullable = false)
    private String cadastradoPorNome;

    @Column(nullable = false)
    private LocalDateTime dataCadastramento;

    @PrePersist
    void prePersist() {
        dataCadastramento = LocalDateTime.now();
    }

    public void inativar() {
        this.status = Status.INATIVO;
    }

    public Long getId() {
        return id;
    }

    public DiaSemana getDia() {
        return dia;
    }

    public void setDia(DiaSemana dia) {
        this.dia = dia;
    }

    public LocalTime getHorarioInicio() {
        return horarioInicio;
    }

    public void setHorarioInicio(LocalTime horarioInicio) {
        this.horarioInicio = horarioInicio;
    }

    public LocalTime getHorarioFim() {
        return horarioFim;
    }

    public void setHorarioFim(LocalTime horarioFim) {
        this.horarioFim = horarioFim;
    }

    public String getSemestre() {
        return semestre;
    }

    public void setSemestre(String semestre) {
        this.semestre = semestre;
    }

    public Status getStatus() {
        return status;
    }

    public Long getCadastradoPorId() {
        return cadastradoPorId;
    }

    public void setCadastradoPorId(Long cadastradoPorId) {
        this.cadastradoPorId = cadastradoPorId;
    }

    public String getCadastradoPorNome() {
        return cadastradoPorNome;
    }

    public void setCadastradoPorNome(String cadastradoPorNome) {
        this.cadastradoPorNome = cadastradoPorNome;
    }

    public LocalDateTime getDataCadastramento() {
        return dataCadastramento;
    }

}
