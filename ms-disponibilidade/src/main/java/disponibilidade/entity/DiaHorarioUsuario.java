package disponibilidade.entity;

import disponibilidade.enums.DiaSemana;
import disponibilidade.enums.Status;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "dia_horario_usuario")
public class DiaHorarioUsuario {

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
    private Long docenteId;

    @Column(nullable = false)
    private String docenteNome;

    @Column(nullable = false)
    private String docenteMatricula;

    @Column(nullable = false)
    private LocalDateTime dataCadastramento;

    @PrePersist
    void prePersist() {
        if (dataCadastramento == null) {
            dataCadastramento = LocalDateTime.now();
        }
        if (status == null) {
            status = Status.ATIVO;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public void setStatus(Status status) {
        this.status = status;
    }

    public Long getDocenteId() {
        return docenteId;
    }

    public void setDocenteId(Long docenteId) {
        this.docenteId = docenteId;
    }

    public String getDocenteNome() {
        return docenteNome;
    }

    public void setDocenteNome(String docenteNome) {
        this.docenteNome = docenteNome;
    }

    public String getDocenteMatricula() {
        return docenteMatricula;
    }

    public void setDocenteMatricula(String docenteMatricula) {
        this.docenteMatricula = docenteMatricula;
    }

    public LocalDateTime getDataCadastramento() {
        return dataCadastramento;
    }

    public void setDataCadastramento(LocalDateTime dataCadastramento) {
        this.dataCadastramento = dataCadastramento;
    }
}
