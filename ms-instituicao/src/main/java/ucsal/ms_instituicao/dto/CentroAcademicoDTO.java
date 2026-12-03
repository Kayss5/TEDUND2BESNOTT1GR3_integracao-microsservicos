package ucsal.ms_instituicao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import ucsal.ms_instituicao.model.entity.CentroAcademico;
import ucsal.ms_instituicao.model.entity.Status;

@Data
@NoArgsConstructor
public class CentroAcademicoDTO {

    private Long id;

    @NotBlank(message = "O nome e obrigatorio")
    private String nome;

    @NotBlank(message = "O coordenador e obrigatorio")
    private String coordenador;

    @NotNull(message = "O iesId e obrigatorio")
    private Long iesId;

    // Preenchidos so na resposta
    private String iesNome;
    private Status status;

    public CentroAcademicoDTO(CentroAcademico ca) {
        this.id = ca.getId();
        this.nome = ca.getNome();
        this.coordenador = ca.getCoordenador();
        this.iesId = ca.getIes().getId();
        this.iesNome = ca.getIes().getNome();
        this.status = ca.getStatus();
    }
}
