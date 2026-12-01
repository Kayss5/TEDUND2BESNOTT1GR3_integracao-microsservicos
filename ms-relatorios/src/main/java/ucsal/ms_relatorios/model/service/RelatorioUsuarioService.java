package ucsal.ms_relatorios.model.service;

import org.springframework.stereotype.Service;
import ucsal.ms_relatorios.dto.entrada.Dados;
import ucsal.ms_relatorios.dto.entrada.UsuarioRequest;
import ucsal.ms_relatorios.dto.saida.RelatorioUsuarioResponse;
import ucsal.ms_relatorios.model.entity.enums.DiaSemana;

import java.time.LocalDateTime;
import java.util.*;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

@Service
public class RelatorioUsuarioService {

    // RF018: o usuário logado emite o relatório dos próprios dias, horários e disciplinas de interesse
    public RelatorioUsuarioResponse relatorio(UsuarioRequest request) {
        Dados.Docente docente = request.docente();
        String semestre = request.semestre().trim();
        Map<Long, Dados.Disciplina> disciplinas =
                RelatorioColaboradorService.porId(request.disciplinas(), Dados.Disciplina::id);

        Map<DiaSemana, List<Dados.Horario>> porDia = request.disponibilidades().stream()
                .filter(h -> docente.id().equals(h.docenteId()))
                .filter(h -> Ordenacao.mesmoSemestre(h.semestre(), semestre))
                .sorted(Ordenacao.DIA_HORARIO)
                .collect(groupingBy(Dados.Horario::dia, () -> new EnumMap<>(DiaSemana.class), toList()));

        List<RelatorioUsuarioResponse.Dia> dias = porDia.entrySet().stream()
                .map(e -> new RelatorioUsuarioResponse.Dia(e.getKey(), e.getValue().stream()
                        .map(h -> new RelatorioUsuarioResponse.Horario(
                                h.id(), h.horarioInicio(), h.horarioFim(), h.status()))
                        .toList()))
                .toList();

        // RN008: prioridade 1 (maior interesse) a 5 (menor interesse)
        List<RelatorioUsuarioResponse.Interesse> interesses = request.interesses().stream()
                .filter(i -> docente.id().equals(i.docenteId()))
                .filter(i -> Ordenacao.mesmoSemestre(i.semestre(), semestre))
                .sorted(Comparator.comparing(Dados.Interesse::prioridade))
                .map(i -> {
                    Dados.Disciplina disciplina = disciplinas.get(i.disciplinaId());
                    return new RelatorioUsuarioResponse.Interesse(
                            i.id(), i.disciplinaId(),
                            disciplina == null ? null : disciplina.sigla(),
                            disciplina == null ? null : disciplina.descricao(),
                            i.prioridade());
                })
                .toList();

        return new RelatorioUsuarioResponse(
                request.emitidoPor(), LocalDateTime.now(), semestre,
                docente.id(), docente.nomeCompleto(), docente.matricula(),
                dias, interesses);
    }
}
