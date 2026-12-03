package ucsal.ms_curso.model.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ucsal.ms_curso.model.entity.Curso;
import ucsal.ms_curso.model.entity.Status;

import java.util.List;

public interface CursoRepository extends JpaRepository<Curso, Long> {

    List<Curso> findAllByStatus(Status status);

    List<Curso> findByCentroAcademicoId(Long centroAcademicoId);
}
