package ucsal.ms_instituicao.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import ucsal.ms_instituicao.model.entity.Ies;

import java.util.List;

@Data
@NoArgsConstructor
public class IesDTO {

    private Long id;
    private String nome;
    private String sigla;
    private String cnpj;
    private String endereco;
    private List<CentroAcademicoDTO> centrosAcademicos;

    public IesDTO(Ies ies) {
        this.id = ies.getId();
        this.nome = ies.getNome();
        this.sigla = ies.getSigla();
        this.cnpj = ies.getCnpj();
        this.endereco = ies.getEndereco();
        this.centrosAcademicos = ies.getCentrosAcademicos().stream()
                .map(CentroAcademicoDTO::new)
                .toList();
    }
}
