package gradehorarios.service;

import gradehorarios.dto.DiaHorarioColaboradorRequest;
import gradehorarios.dto.DiaHorarioColaboradorResponse;
import gradehorarios.entity.DiaHorarioColaborador;
import gradehorarios.enums.DiaSemana;
import gradehorarios.enums.Status;
import gradehorarios.repository.DiaHorarioColaboradorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
public class DiaHorarioColaboradorService {

    // SEG a SAB (ordem do enum), depois horário de início e fim
    private static final Comparator<DiaHorarioColaborador> ORDEM_DIA_HORARIO = Comparator
            .comparing(DiaHorarioColaborador::getDia)
            .thenComparing(DiaHorarioColaborador::getHorarioInicio)
            .thenComparing(DiaHorarioColaborador::getHorarioFim);

    private final DiaHorarioColaboradorRepository repository;

    public DiaHorarioColaboradorService(DiaHorarioColaboradorRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<DiaHorarioColaboradorResponse> listar(String semestre, DiaSemana dia, Status status) {
        String filtroSemestre = semestre == null || semestre.isBlank() ? null : semestre.trim();
        return repository.buscar(filtroSemestre, dia, status).stream()
                .sorted(ORDEM_DIA_HORARIO)
                .map(DiaHorarioColaboradorResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DiaHorarioColaboradorResponse buscarPorId(Long id) {
        return DiaHorarioColaboradorResponse.from(buscarEntidade(id));
    }

    @Transactional
    public DiaHorarioColaboradorResponse cadastrar(DiaHorarioColaboradorRequest request) {
        if (!request.horarioInicio().isBefore(request.horarioFim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O horário de início deve ser anterior ao horário de fim");
        }
        String semestre = request.semestre().trim();
        DiaHorarioColaborador horario = new DiaHorarioColaborador();
        horario.setDia(request.dia());
        horario.setHorarioInicio(request.horarioInicio());
        horario.setHorarioFim(request.horarioFim());
        horario.setSemestre(semestre);
        horario.setCadastradoPorId(request.cadastradoPorId());
        horario.setCadastradoPorNome(request.cadastradoPorNome().trim());
        return DiaHorarioColaboradorResponse.from(repository.saveAndFlush(horario));
    }

    @Transactional
    public DiaHorarioColaboradorResponse inativar(Long id) {
        DiaHorarioColaborador horario = buscarEntidade(id);
        horario.inativar();
        return DiaHorarioColaboradorResponse.from(horario);
    }

    @Transactional
    public List<DiaHorarioColaboradorResponse> inativarDia(String semestre, DiaSemana dia) {
        List<DiaHorarioColaborador> horarios = repository
                .findAllBySemestreAndDiaAndStatus(semestre.trim(), dia, Status.ATIVO);
        horarios.forEach(DiaHorarioColaborador::inativar);
        return horarios.stream()
                .sorted(ORDEM_DIA_HORARIO)
                .map(DiaHorarioColaboradorResponse::from)
                .toList();
    }

    private DiaHorarioColaborador buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Horário não encontrado: " + id));
    }
}
