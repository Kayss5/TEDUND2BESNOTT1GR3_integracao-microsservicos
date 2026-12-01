package ucsal.ms_relatorios.model.service;

import org.springframework.stereotype.Service;
import ucsal.ms_relatorios.dto.entrada.Dados;
import ucsal.ms_relatorios.dto.entrada.DocentesRequest;
import ucsal.ms_relatorios.dto.entrada.EstruturaRequest;
import ucsal.ms_relatorios.dto.saida.RelatorioDocentesResponse;
import ucsal.ms_relatorios.dto.saida.RelatorioEstruturaResponse;

import java.time.LocalDateTime;
import java.util.*;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

@Service
public class RelatorioAdministradorService {

    // Requisito 5.1: estrutura completa IES -> Centro Acadêmico -> Curso
    public RelatorioEstruturaResponse estrutura(EstruturaRequest request) {
        // Separar os CAs por IES e os cursos por CA, usando só os ids (era JOIN no monólito)
        Map<Long, List<Dados.CentroAcademico>> casPorIes = request.centrosAcademicos().stream()
                .filter(ca -> ca.iesId() != null)
                .sorted(Ordenacao.porTexto(Dados.CentroAcademico::nome))
                .collect(groupingBy(Dados.CentroAcademico::iesId, LinkedHashMap::new, toList()));

        Map<Long, List<Dados.Curso>> cursosPorCa = request.cursos().stream()
                .filter(curso -> curso.centroAcademicoId() != null)
                .sorted(Ordenacao.porTexto(Dados.Curso::descricao))
                .collect(groupingBy(Dados.Curso::centroAcademicoId, LinkedHashMap::new, toList()));

        // Montar a árvore do relatório
        List<RelatorioEstruturaResponse.Ies> instituicoes = request.ies().stream()
                .sorted(Ordenacao.porTexto(Dados.Ies::nome))
                .map(ies -> new RelatorioEstruturaResponse.Ies(
                        ies.id(), ies.sigla(), ies.nome(), ies.status(),
                        casPorIes.getOrDefault(ies.id(), List.of()).stream()
                                .map(ca -> new RelatorioEstruturaResponse.CentroAcademico(
                                        ca.id(), ca.nome(), ca.status(),
                                        cursosPorCa.getOrDefault(ca.id(), List.of()).stream()
                                                .map(curso -> new RelatorioEstruturaResponse.Curso(
                                                        curso.id(), curso.sigla(), curso.descricao(), curso.status()))
                                                .toList()))
                                .toList()))
                .toList();

        return new RelatorioEstruturaResponse(request.emitidoPor(), LocalDateTime.now(), instituicoes);
    }

    // Requisito 5.2: docentes com o Centro Acadêmico de cada um
    public RelatorioDocentesResponse docentes(DocentesRequest request) {
        // Dicionário: id do CA -> nome do CA
        Map<Long, String> nomeDoCa = new HashMap<>();
        for (Dados.CentroAcademico ca : request.centrosAcademicos()) {
            nomeDoCa.put(ca.id(), ca.nome());
        }

        List<RelatorioDocentesResponse.Docente> lista = request.docentes().stream()
                .sorted(Ordenacao.porTexto(Dados.Docente::nomeCompleto))
                .map(d -> new RelatorioDocentesResponse.Docente(
                        d.id(), d.matricula(), d.nomeCompleto(), d.email(),
                        d.status(), d.motivoInatividade(), nomeDoCa.get(d.centroAcademicoId())))
                .toList();

        return new RelatorioDocentesResponse(request.emitidoPor(), LocalDateTime.now(), lista);
    }
}
