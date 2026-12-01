package ucsal.ms_instituicao.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import ucsal.ms_instituicao.model.entity.CentroAcademico;

@Data
@NoArgsConstructor
public class CentroAcademicoDTO {

    private Long id;
    private String nome;
    private String curso;
    private String presidente;
    private Long iesId;

    public CentroAcademicoDTO(CentroAcademico ca) {
        this.id = ca.getId();
        this.nome = ca.getNome();
        this.curso = ca.getCurso();
        this.presidente = ca.getPresidente();
        this.iesId = ca.getIes().getId();
    }
}
