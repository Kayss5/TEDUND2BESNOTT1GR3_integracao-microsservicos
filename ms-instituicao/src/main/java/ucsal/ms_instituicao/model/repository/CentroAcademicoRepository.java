package ucsal.ms_instituicao.model.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ucsal.ms_instituicao.model.entity.CentroAcademico;
import ucsal.ms_instituicao.model.entity.Status;

import java.util.List;

public interface CentroAcademicoRepository extends JpaRepository<CentroAcademico, Long> {

    List<CentroAcademico> findByIesId(Long iesId);

    List<CentroAcademico> findAllByStatus(Status status);
}
