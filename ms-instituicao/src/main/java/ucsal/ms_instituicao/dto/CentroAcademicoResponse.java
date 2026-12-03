package ucsal.ms_instituicao.dto;

import ucsal.ms_instituicao.model.entity.CentroAcademico;
import ucsal.ms_instituicao.model.entity.Status;

import java.time.LocalDateTime;

// Mesmo contrato do CentroAcademicoResponse do monolito
public record CentroAcademicoResponse(
        Long id,
        String nome,
        String emailCentral,
        String telefoneCentral,
        String coordenador,
        Long iesId,
        String iesNome,
        Status status,
        LocalDateTime dataCadastramento
) {

    public static CentroAcademicoResponse from(CentroAcademico ca) {
        return new CentroAcademicoResponse(
                ca.getId(),
                ca.getNome(),
                ca.getEmailCentral(),
                ca.getTelefoneCentral(),
                ca.getCoordenador(),
                ca.getIes().getId(),
                ca.getIes().getNome(),
                ca.getStatus(),
                ca.getDataCadastramento()
        );
    }
}
