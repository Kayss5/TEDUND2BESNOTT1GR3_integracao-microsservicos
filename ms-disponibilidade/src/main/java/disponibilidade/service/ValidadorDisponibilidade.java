package disponibilidade.service;

import disponibilidade.dto.GradeAtivaItem;
import disponibilidade.enums.DiaSemana;
import disponibilidade.enums.Status;
import org.springframework.stereotype.Component;

import java.time.LocalTime;

@Component
public class ValidadorDisponibilidade {

    public boolean validarIntervalo(DiaSemana dia, LocalTime inicio, LocalTime fim,
                                   String semestre, GradeAtivaItem grade) {
        return grade.status() == Status.ATIVO
                && grade.dia() == dia
                && grade.semestre().trim().equals(semestre)
                && inicio.isBefore(fim)
                && !inicio.isBefore(grade.horarioInicio())
                && !fim.isAfter(grade.horarioFim());
    }
}
