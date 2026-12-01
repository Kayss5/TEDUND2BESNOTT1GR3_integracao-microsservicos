package ucsal.ms_relatorios.model.service;

import ucsal.ms_relatorios.dto.entrada.Dados;

import java.util.Comparator;
import java.util.function.Function;

// Ordens usadas pelos relatórios (as mesmas do monólito)
final class Ordenacao {

    private Ordenacao() {
    }

    // SEG a SAB (ordem do enum), depois horário de início e fim
    static final Comparator<Dados.Horario> DIA_HORARIO = Comparator
            .comparing(Dados.Horario::dia)
            .thenComparing(Dados.Horario::horarioInicio)
            .thenComparing(Dados.Horario::horarioFim);

    // Ordem alfabética; textos nulos vão para o fim
    static <T> Comparator<T> porTexto(Function<T, String> campo) {
        return Comparator.comparing(campo, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    // Mesmo semestre (ignora espaços). Registro sem semestre é aceito: o gateway já filtrou.
    static boolean mesmoSemestre(String semestreDoRegistro, String semestre) {
        return semestreDoRegistro == null || semestreDoRegistro.trim().equals(semestre);
    }
}
