package ucsal.ms_instituicao.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;
import ucsal.ms_instituicao.model.entity.Ies;
import ucsal.ms_instituicao.model.entity.Status;

import java.util.List;

@Data
@NoArgsConstructor
public class IesDTO {

    private Long id;

    @NotBlank(message = "O nome e obrigatorio")
    private String nome;

    @NotBlank(message = "A sigla e obrigatoria")
    private String sigla;

    private String cnpj;
    private String endereco;

    // Preenchidos so na resposta
    private Status status;
    private List<CentroAcademicoDTO> centrosAcademicos;

    public IesDTO(Ies ies) {
        this.id = ies.getId();
        this.nome = ies.getNome();
        this.sigla = ies.getSigla();
        this.cnpj = ies.getCnpj();
        this.endereco = ies.getEndereco();
        this.status = ies.getStatus();
        this.centrosAcademicos = ies.getCentrosAcademicos().stream()
                .map(CentroAcademicoDTO::new)
                .toList();
    }
}
