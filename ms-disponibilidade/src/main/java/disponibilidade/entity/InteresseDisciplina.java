package disponibilidade.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "interesse_disciplina")
public class InteresseDisciplina {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long disciplinaId;

    @Column(nullable = false)
    private String disciplinaSigla;

    @Column(nullable = false)
    private String disciplinaDescricao;

    @Column(nullable = false)
    private Integer prioridade;

    @Column(nullable = false)
    private String semestre;

    @Column(nullable = false)
    private Long docenteId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDisciplinaId() {
        return disciplinaId;
    }

    public void setDisciplinaId(Long disciplinaId) {
        this.disciplinaId = disciplinaId;
    }

    public String getDisciplinaSigla() {
        return disciplinaSigla;
    }

    public void setDisciplinaSigla(String disciplinaSigla) {
        this.disciplinaSigla = disciplinaSigla;
    }

    public String getDisciplinaDescricao() {
        return disciplinaDescricao;
    }

    public void setDisciplinaDescricao(String disciplinaDescricao) {
        this.disciplinaDescricao = disciplinaDescricao;
    }

    public Integer getPrioridade() {
        return prioridade;
    }

    public void setPrioridade(Integer prioridade) {
        this.prioridade = prioridade;
    }

    public String getSemestre() {
        return semestre;
    }

    public void setSemestre(String semestre) {
        this.semestre = semestre;
    }

    public Long getDocenteId() {
        return docenteId;
    }

    public void setDocenteId(Long docenteId) {
        this.docenteId = docenteId;
    }
}
