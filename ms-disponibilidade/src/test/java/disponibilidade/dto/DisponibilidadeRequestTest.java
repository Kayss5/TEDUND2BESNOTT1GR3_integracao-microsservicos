package disponibilidade.dto;

import disponibilidade.enums.DiaSemana;
import disponibilidade.enums.Status;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DisponibilidadeRequestTest {

    @Test
    void deveValidarOsCamposDosItensDaGrade() {
        var inicio = LocalTime.of(8, 0);
        var fim = LocalTime.of(10, 0);
        var itensInvalidos = List.of(
                new GradeAtivaItem(null, inicio, fim, "2026.2", Status.ATIVO),
                new GradeAtivaItem(DiaSemana.SEGUNDA, null, fim, "2026.2", Status.ATIVO),
                new GradeAtivaItem(DiaSemana.SEGUNDA, inicio, null, "2026.2", Status.ATIVO),
                new GradeAtivaItem(DiaSemana.SEGUNDA, inicio, fim, null, Status.ATIVO),
                new GradeAtivaItem(DiaSemana.SEGUNDA, inicio, fim, " ", Status.ATIVO),
                new GradeAtivaItem(DiaSemana.SEGUNDA, inicio, fim, "2026.2", null));

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (var item : itensInvalidos) {
                assertFalse(validator.validate(disponibilidade(List.of(item))).isEmpty());
            }
        }
    }

    @Test
    void deveRejeitarItemNuloNaGrade() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var request = disponibilidade(Arrays.asList((GradeAtivaItem) null));
            assertFalse(factory.getValidator().validate(request).isEmpty());
        }
    }

    @Test
    void deveAceitarGradeCompleta() {
        var item = new GradeAtivaItem(DiaSemana.SEGUNDA,
                LocalTime.of(7, 0), LocalTime.of(12, 0), "2026.2", Status.ATIVO);

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertTrue(factory.getValidator().validate(disponibilidade(List.of(item))).isEmpty());
        }
    }

    private DisponibilidadeRequest disponibilidade(List<GradeAtivaItem> grade) {
        return new DisponibilidadeRequest(DiaSemana.SEGUNDA,
                LocalTime.of(8, 0), LocalTime.of(10, 0), "2026.2",
                10L, "Docente Teste", "TESTE-10", grade);
    }
}
