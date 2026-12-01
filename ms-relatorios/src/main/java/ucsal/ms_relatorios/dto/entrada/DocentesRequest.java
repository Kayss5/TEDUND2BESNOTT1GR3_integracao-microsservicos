package ucsal.ms_relatorios.dto.entrada;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

// Requisito 5.2: docentes com o Centro Acadêmico de cada um
public record DocentesRequest(
        @NotBlank(message = "Quem emitiu o relatório é obrigatório")
        String emitidoPor,
        List<Dados.@Valid Docente> docentes,
        List<Dados.@Valid CentroAcademico> centrosAcademicos) {

    public DocentesRequest {
        docentes = Dados.lista(docentes);
        centrosAcademicos = Dados.lista(centrosAcademicos);
    }
}
