package ucsal.ms_instituicao.dto;

import ucsal.ms_instituicao.model.entity.Ies;
import ucsal.ms_instituicao.model.entity.Status;

import java.time.LocalDateTime;

// Mesmo contrato do IesResponse do monolito (aqui o campo de data se chama dataCadastro)
public record IesResponse(
        Long id,
        String sigla,
        String nome,
        String emailCentral,
        String telefoneCentral,
        String nomeReitor,
        String proReitorias,
        Status status,
        LocalDateTime dataCadastro) {

    public static IesResponse from(Ies ies) {
        return new IesResponse(
                ies.getId(),
                ies.getSigla(),
                ies.getNome(),
                ies.getEmailCentral(),
                ies.getTelefoneCentral(),
                ies.getReitor(),
                ies.getProReitorias(),
                ies.getStatus(),
                ies.getDataCadastramento());
    }
}
