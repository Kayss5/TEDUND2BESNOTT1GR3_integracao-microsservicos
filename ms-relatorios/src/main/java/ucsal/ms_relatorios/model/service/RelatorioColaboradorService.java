package ucsal.ms_relatorios.model.service;

import org.springframework.stereotype.Service;
import ucsal.ms_relatorios.dto.entrada.Dados;
import ucsal.ms_relatorios.dto.entrada.DiasHorariosRequest;
import ucsal.ms_relatorios.dto.entrada.MapaDisponibilidadeRequest;
import ucsal.ms_relatorios.dto.saida.MapaDisponibilidadeResponse;
import ucsal.ms_relatorios.dto.saida.RelatorioDiasHorariosResponse;
import ucsal.ms_relatorios.model.entity.enums.DiaSemana;
import ucsal.ms_relatorios.model.entity.enums.StatusCadastro;

import java.time.LocalTime;
import java.util.*;
import java.util.function.Function;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toMap;

@Service
public class RelatorioColaboradorService {

    private static final Comparator<Dados.Docente> ORDEM_DOCENTE = Ordenacao.porTexto(Dados.Docente::nomeCompleto);

    // RF014: dias e horários cadastrados pelo colaborador no semestre
    public RelatorioDiasHorariosResponse diasHorarios(DiasHorariosRequest request) {
        String semestre = request.semestre().trim();
        Map<Long, Dados.Docente> docentes = porId(request.docentes(), Dados.Docente::id);

        Map<DiaSemana, List<Dados.Horario>> porDia = request.horarios().stream()
                .filter(h -> Ordenacao.mesmoSemestre(h.semestre(), semestre))
                .filter(h -> request.status() == null || h.status() == request.status())
                .sorted(Ordenacao.DIA_HORARIO)
                .collect(groupingBy(Dados.Horario::dia, () -> new EnumMap<>(DiaSemana.class), toList()));

        List<RelatorioDiasHorariosResponse.Dia> dias = porDia.entrySet().stream()
                .map(e -> new RelatorioDiasHorariosResponse.Dia(e.getKey(), e.getValue().stream()
                        .map(h -> new RelatorioDiasHorariosResponse.Horario(
                                h.id(), h.horarioInicio(), h.horarioFim(), h.status(),
                                nomeDoDocente(docentes, h.docenteId())))
                        .toList()))
                .toList();

        return new RelatorioDiasHorariosResponse(semestre, dias);
    }

    // RF015: mapa de disponibilidade com base nos dias/horários e interesses lançados pelos usuários
    public MapaDisponibilidadeResponse mapaDisponibilidade(MapaDisponibilidadeRequest request) {
        String semestre = request.semestre().trim();
        Map<Long, Dados.Docente> docentes = porId(request.docentes(), Dados.Docente::id);
        Map<Long, Dados.Disciplina> disciplinas = porId(request.disciplinas(), Dados.Disciplina::id);

        // Como no monólito: disponibilidade ATIVA de docente ATIVO
        List<Dados.Horario> disponibilidades = request.disponibilidades().stream()
                .filter(d -> Ordenacao.mesmoSemestre(d.semestre(), semestre))
                .filter(d -> d.status() == StatusCadastro.ATIVO)
                .filter(d -> docenteAtivo(docentes, d.docenteId()))
                .toList();

        // Como no monólito: interesses do semestre de docentes ATIVOS
        List<Dados.Interesse> interesses = request.interesses().stream()
                .filter(i -> Ordenacao.mesmoSemestre(i.semestre(), semestre))
                .filter(i -> docenteAtivo(docentes, i.docenteId()))
                .toList();

        return new MapaDisponibilidadeResponse(
                semestre,
                montarDias(disponibilidades, docentes),
                montarDocentes(disponibilidades, interesses, docentes, disciplinas));
    }

    private List<MapaDisponibilidadeResponse.Dia> montarDias(List<Dados.Horario> disponibilidades,
                                                             Map<Long, Dados.Docente> docentes) {
        // dia -> faixa de horário -> docentes (sem repetir)
        Map<DiaSemana, Map<Faixa, Map<Long, Dados.Docente>>> porDia = new EnumMap<>(DiaSemana.class);
        disponibilidades.stream()
                .sorted(Ordenacao.DIA_HORARIO)
                .forEach(d -> porDia
                        .computeIfAbsent(d.dia(), k -> new LinkedHashMap<>())
                        .computeIfAbsent(new Faixa(d.horarioInicio(), d.horarioFim()), k -> new LinkedHashMap<>())
                        .putIfAbsent(d.docenteId(), docentes.get(d.docenteId())));

        List<MapaDisponibilidadeResponse.Dia> dias = new ArrayList<>();
        porDia.forEach((dia, faixas) -> dias.add(new MapaDisponibilidadeResponse.Dia(dia, faixas.entrySet().stream()
                .map(f -> new MapaDisponibilidadeResponse.Horario(f.getKey().inicio(), f.getKey().fim(),
                        f.getValue().values().stream()
                                .sorted(ORDEM_DOCENTE)
                                .map(doc -> new MapaDisponibilidadeResponse.DocenteResumo(
                                        doc.id(), doc.nomeCompleto(), doc.matricula()))
                                .toList()))
                .toList())));
        return dias;
    }

    private List<MapaDisponibilidadeResponse.DocenteInteresses> montarDocentes(
            List<Dados.Horario> disponibilidades, List<Dados.Interesse> interesses,
            Map<Long, Dados.Docente> docentes, Map<Long, Dados.Disciplina> disciplinas) {

        // Docentes que lançaram disponibilidade ou interesse
        Map<Long, Dados.Docente> envolvidos = new LinkedHashMap<>();
        disponibilidades.forEach(d -> envolvidos.putIfAbsent(d.docenteId(), docentes.get(d.docenteId())));
        interesses.forEach(i -> envolvidos.putIfAbsent(i.docenteId(), docentes.get(i.docenteId())));

        // RN008: prioridade 1 (maior interesse) a 5 (menor interesse)
        Map<Long, List<Dados.Interesse>> interessesPorDocente = interesses.stream()
                .sorted(Comparator.comparing(Dados.Interesse::prioridade))
                .collect(groupingBy(Dados.Interesse::docenteId));

        return envolvidos.values().stream()
                .sorted(ORDEM_DOCENTE)
                .map(doc -> new MapaDisponibilidadeResponse.DocenteInteresses(
                        doc.id(), doc.nomeCompleto(), doc.matricula(),
                        interessesPorDocente.getOrDefault(doc.id(), List.of()).stream()
                                .map(i -> {
                                    Dados.Disciplina disciplina = disciplinas.get(i.disciplinaId());
                                    return new MapaDisponibilidadeResponse.Interesse(
                                            i.disciplinaId(),
                                            disciplina == null ? null : disciplina.sigla(),
                                            disciplina == null ? null : disciplina.descricao(),
                                            i.prioridade());
                                })
                                .toList()))
                .toList();
    }

    private static boolean docenteAtivo(Map<Long, Dados.Docente> docentes, Long docenteId) {
        Dados.Docente docente = docentes.get(docenteId);
        return docente != null && docente.status() == StatusCadastro.ATIVO;
    }

    private static String nomeDoDocente(Map<Long, Dados.Docente> docentes, Long docenteId) {
        Dados.Docente docente = docentes.get(docenteId);
        return docente == null ? null : docente.nomeCompleto();
    }

    // Dicionário id -> registro (se o gateway mandar o mesmo id duas vezes, fica o primeiro)
    static <T> Map<Long, T> porId(List<T> registros, Function<T, Long> id) {
        return registros.stream().collect(toMap(id, Function.identity(), (a, b) -> a, HashMap::new));
    }

    private record Faixa(LocalTime inicio, LocalTime fim) {
    }
}
