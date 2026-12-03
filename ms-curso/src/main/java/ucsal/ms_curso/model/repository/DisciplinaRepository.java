package ucsal.ms_curso.model.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ucsal.ms_curso.model.entity.Disciplina;
import ucsal.ms_curso.model.entity.Status;

import java.util.List;

public interface DisciplinaRepository extends JpaRepository<Disciplina, Long> {

    List<Disciplina> findByCursoId(Long cursoId);

    List<Disciplina> findAllByStatus(Status status);
}
