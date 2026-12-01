package ucsal.ms_mapa_final.model.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ucsal.ms_mapa_final.model.entity.MapaFinal;
import ucsal.ms_mapa_final.model.entity.enums.StatusCadastro;

import java.util.List;

public interface MapaFinalRepository extends JpaRepository<MapaFinal, Long> {

    List<MapaFinal> findAllBySemestre(String semestre);

    boolean existsByDiaHorarioUsuarioIdAndStatus(Long diaHorarioUsuarioId, StatusCadastro status);

    boolean existsByDiaHorarioUsuarioIdAndStatusAndIdNot(Long diaHorarioUsuarioId, StatusCadastro status, Long id);
}
