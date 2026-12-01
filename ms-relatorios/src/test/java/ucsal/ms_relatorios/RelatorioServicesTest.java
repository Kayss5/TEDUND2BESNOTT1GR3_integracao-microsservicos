package ucsal.ms_relatorios;

import org.junit.jupiter.api.Test;
import ucsal.ms_relatorios.dto.entrada.*;
import ucsal.ms_relatorios.dto.saida.*;
import ucsal.ms_relatorios.model.service.RelatorioAdministradorService;
import ucsal.ms_relatorios.model.service.RelatorioColaboradorService;
import ucsal.ms_relatorios.model.service.RelatorioUsuarioService;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static ucsal.ms_relatorios.model.entity.enums.DiaSemana.*;
import static ucsal.ms_relatorios.model.entity.enums.StatusCadastro.ATIVO;
import static ucsal.ms_relatorios.model.entity.enums.StatusCadastro.INATIVO;

// Testes de unidade: os relatórios são funções dos dados recebidos (sem banco, sem Spring)
class RelatorioServicesTest {

    private final RelatorioAdministradorService administrador = new RelatorioAdministradorService();
    private final RelatorioColaboradorService colaborador = new RelatorioColaboradorService();
    private final RelatorioUsuarioService usuario = new RelatorioUsuarioService();

    private final Dados.Docente ana = docente(1L, "Ana", ATIVO);
    private final Dados.Docente bruno = docente(2L, "Bruno", ATIVO);
    private final Dados.Docente carla = docente(3L, "Carla", INATIVO);

    @Test
    void estruturaMontaArvoreIesCentroCursoPorIdEOrdenada() {
        EstruturaRequest request = new EstruturaRequest("admin@ucsal.br",
                List.of(new Dados.Ies(2L, "UFBA", "Universidade Federal", ATIVO),
                        new Dados.Ies(1L, "UCSAL", "Católica do Salvador", ATIVO)),
                List.of(new Dados.CentroAcademico(10L, "Saúde", ATIVO, 1L),
                        new Dados.CentroAcademico(11L, "Engenharias", ATIVO, 1L)),
                List.of(new Dados.Curso(100L, "SI", "Sistemas de Informação", ATIVO, 11L),
                        new Dados.Curso(101L, "ADS", "Análise e Desenvolvimento", ATIVO, 11L),
                        new Dados.Curso(102L, "ENF", "Enfermagem", INATIVO, 10L)));

        RelatorioEstruturaResponse r = administrador.estrutura(request);

        assertEquals("admin@ucsal.br", r.emitidoPor());
        assertNotNull(r.dataEmissao());
        assertEquals(List.of("Católica do Salvador", "Universidade Federal"),
                r.instituicoes().stream().map(RelatorioEstruturaResponse.Ies::nome).toList());
        RelatorioEstruturaResponse.Ies ucsal = r.instituicoes().get(0);
        assertEquals(List.of("Engenharias", "Saúde"),
                ucsal.centrosAcademicos().stream().map(RelatorioEstruturaResponse.CentroAcademico::nome).toList());
        assertEquals(List.of("ADS", "SI"), ucsal.centrosAcademicos().get(0).cursos().stream()
                .map(RelatorioEstruturaResponse.Curso::sigla).toList());
        assertTrue(r.instituicoes().get(1).centrosAcademicos().isEmpty());
    }

    @Test
    void docentesTrazemONomeDoCentroAcademicoPeloId() {
        DocentesRequest request = new DocentesRequest("admin@ucsal.br",
                List.of(docenteNoCa(2L, "Bruno", 11L), docenteNoCa(1L, "Ana", 10L), docenteNoCa(3L, "Caio", 99L)),
                List.of(new Dados.CentroAcademico(10L, "Saúde", ATIVO, 1L),
                        new Dados.CentroAcademico(11L, "Engenharias", ATIVO, 1L)));

        RelatorioDocentesResponse r = administrador.docentes(request);

        assertEquals(List.of("Ana", "Bruno", "Caio"),
                r.docentes().stream().map(RelatorioDocentesResponse.Docente::nomeCompleto).toList());
        assertEquals("Saúde", r.docentes().get(0).centroAcademico());
        assertEquals("Engenharias", r.docentes().get(1).centroAcademico());
        assertNull(r.docentes().get(2).centroAcademico()); // CA não enviado pelo gateway
    }

    @Test
    void diasHorariosAgrupaPorDiaFiltraSemestreEStatusEMostraQuemCadastrou() {
        DiasHorariosRequest request = new DiasHorariosRequest(" 2027.1 ", null, "colab@ucsal.br",
                List.of(horario(1L, 1L, "2027.1", TERCA, 19, ATIVO),
                        horario(2L, 2L, "2027.1", SEGUNDA, 21, ATIVO),
                        horario(3L, 1L, "2027.1", SEGUNDA, 19, INATIVO),
                        horario(4L, 1L, "2026.2", SEGUNDA, 19, ATIVO)),
                List.of(ana, bruno));

        RelatorioDiasHorariosResponse r = colaborador.diasHorarios(request);

        assertEquals("2027.1", r.semestre());
        assertEquals(List.of(SEGUNDA, TERCA), r.dias().stream().map(RelatorioDiasHorariosResponse.Dia::dia).toList());
        List<RelatorioDiasHorariosResponse.Horario> segunda = r.dias().get(0).horarios();
        assertEquals(List.of(3L, 2L), segunda.stream().map(RelatorioDiasHorariosResponse.Horario::id).toList());
        assertEquals("Ana", segunda.get(0).cadastradoPor());
        assertEquals("Bruno", segunda.get(1).cadastradoPor());

        RelatorioDiasHorariosResponse soAtivos = colaborador.diasHorarios(new DiasHorariosRequest(
                "2027.1", ATIVO, null, request.horarios(), request.docentes()));
        assertEquals(List.of(2L), soAtivos.dias().get(0).horarios().stream()
                .map(RelatorioDiasHorariosResponse.Horario::id).toList());
    }

    @Test
    void mapaDisponibilidadeUsaSoDisponibilidadesAtivasDeDocentesAtivos() {
        MapaDisponibilidadeRequest request = new MapaDisponibilidadeRequest("2027.1", null,
                List.of(horario(1L, 2L, "2027.1", SEGUNDA, 19, ATIVO),   // Bruno
                        horario(2L, 1L, "2027.1", SEGUNDA, 19, ATIVO),   // Ana, mesma faixa
                        horario(3L, 1L, "2027.1", TERCA, 19, INATIVO),   // inativa: fora
                        horario(4L, 3L, "2027.1", QUARTA, 19, ATIVO),    // docente inativo: fora
                        horario(5L, 1L, "2026.2", QUINTA, 19, ATIVO)),   // outro semestre: fora
                List.of(new Dados.Interesse(1L, 1L, 50L, "2027.1", 2),
                        new Dados.Interesse(2L, 1L, 51L, "2027.1", 1),
                        new Dados.Interesse(3L, 3L, 50L, "2027.1", 1)),  // docente inativo: fora
                List.of(ana, bruno, carla),
                List.of(new Dados.Disciplina(50L, "ESW", "Engenharia de Software"),
                        new Dados.Disciplina(51L, "BD", "Banco de Dados")));

        MapaDisponibilidadeResponse r = colaborador.mapaDisponibilidade(request);

        assertEquals(1, r.dias().size());
        MapaDisponibilidadeResponse.Horario faixa = r.dias().get(0).horarios().get(0);
        assertEquals(LocalTime.of(19, 0), faixa.horarioInicio());
        assertEquals(List.of("Ana", "Bruno"),
                faixa.docentes().stream().map(MapaDisponibilidadeResponse.DocenteResumo::nomeCompleto).toList());

        assertEquals(List.of("Ana", "Bruno"),
                r.docentes().stream().map(MapaDisponibilidadeResponse.DocenteInteresses::nomeCompleto).toList());
        // RN008: prioridade 1 primeiro
        assertEquals(List.of("BD", "ESW"), r.docentes().get(0).disciplinasInteresse().stream()
                .map(MapaDisponibilidadeResponse.Interesse::sigla).toList());
        assertTrue(r.docentes().get(1).disciplinasInteresse().isEmpty());
    }

    @Test
    void relatorioDoUsuarioTrazSoOsDadosDoProprioDocenteNoSemestre() {
        UsuarioRequest request = new UsuarioRequest("ana@ucsal.br", "2027.1", ana,
                List.of(horario(1L, 1L, "2027.1", TERCA, 19, ATIVO),
                        horario(2L, 1L, "2027.1", SEGUNDA, 19, INATIVO),
                        horario(3L, 2L, "2027.1", SEGUNDA, 19, ATIVO),   // de outro docente
                        horario(4L, 1L, "2026.2", SEGUNDA, 19, ATIVO)),  // outro semestre
                List.of(new Dados.Interesse(7L, 1L, 50L, "2027.1", 3),
                        new Dados.Interesse(8L, 1L, 51L, "2027.1", 1),
                        new Dados.Interesse(9L, 2L, 50L, "2027.1", 1)),
                List.of(new Dados.Disciplina(50L, "ESW", "Engenharia de Software"),
                        new Dados.Disciplina(51L, "BD", "Banco de Dados")));

        RelatorioUsuarioResponse r = usuario.relatorio(request);

        assertEquals("ana@ucsal.br", r.emitidoPor());
        assertEquals(1L, r.docenteId());
        assertEquals(List.of(SEGUNDA, TERCA), r.dias().stream().map(RelatorioUsuarioResponse.Dia::dia).toList());
        assertEquals(2L, r.dias().get(0).horarios().get(0).id());
        assertEquals(List.of(8L, 7L), r.disciplinasInteresse().stream()
                .map(RelatorioUsuarioResponse.Interesse::id).toList());
        assertEquals("BD", r.disciplinasInteresse().get(0).sigla());
    }

    @Test
    void listasAusentesViramVazias() {
        RelatorioEstruturaResponse r = administrador.estrutura(new EstruturaRequest("admin", null, null, null));
        assertTrue(r.instituicoes().isEmpty());
    }

    private static Dados.Docente docente(Long id, String nome, ucsal.ms_relatorios.model.entity.enums.StatusCadastro status) {
        return new Dados.Docente(id, "M" + id, nome, nome.toLowerCase() + "@ucsal.br", status, null, 10L);
    }

    private static Dados.Docente docenteNoCa(Long id, String nome, Long caId) {
        return new Dados.Docente(id, "M" + id, nome, null, ATIVO, null, caId);
    }

    private static Dados.Horario horario(Long id, Long docenteId, String semestre,
                                         ucsal.ms_relatorios.model.entity.enums.DiaSemana dia, int hora,
                                         ucsal.ms_relatorios.model.entity.enums.StatusCadastro status) {
        return new Dados.Horario(id, docenteId, semestre, dia, LocalTime.of(hora, 0), LocalTime.of(hora + 2, 0), status);
    }
}
