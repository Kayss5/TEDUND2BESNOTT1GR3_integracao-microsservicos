package ucsal.ms_relatorios.dto.entrada;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

// Requisito 5.1: IES -> Centro Acadêmico -> Curso
public record EstruturaRequest(
        @NotBlank(message = "Quem emitiu o relatório é obrigatório")
        String emitidoPor,
        List<Dados.@Valid Ies> ies,
        List<Dados.@Valid CentroAcademico> centrosAcademicos,
        List<Dados.@Valid Curso> cursos) {

    public EstruturaRequest {
        ies = Dados.lista(ies);
        centrosAcademicos = Dados.lista(centrosAcademicos);
        cursos = Dados.lista(cursos);
    }
}
