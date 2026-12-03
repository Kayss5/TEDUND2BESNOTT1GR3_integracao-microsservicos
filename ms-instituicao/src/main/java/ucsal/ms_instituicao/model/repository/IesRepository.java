package ucsal.ms_instituicao.model.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ucsal.ms_instituicao.model.entity.Ies;

public interface IesRepository extends JpaRepository<Ies, Long> {

    boolean existsBySigla(String sigla);

    boolean existsBySiglaAndIdNot(String sigla, Long id);
}
