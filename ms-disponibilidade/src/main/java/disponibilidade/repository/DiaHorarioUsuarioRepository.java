package disponibilidade.repository;

import disponibilidade.entity.DiaHorarioUsuario;
import disponibilidade.enums.DiaSemana;
import disponibilidade.enums.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalTime;
import java.util.List;

public interface DiaHorarioUsuarioRepository extends JpaRepository<DiaHorarioUsuario, Long> {
    @Query("""
            select d from DiaHorarioUsuario d
            where (:semestre is null or d.semestre = :semestre)
              and (:docenteId is null or d.docenteId = :docenteId)
              and (:status is null or d.status = :status)
            order by d.dia asc, d.horarioInicio asc, d.horarioFim asc
            """)
    List<DiaHorarioUsuario> buscar(
            @Param("semestre") String semestre,
            @Param("docenteId") Long docenteId,
            @Param("status") Status status);

    boolean existsByDocenteIdAndDiaAndHorarioInicioAndHorarioFimAndSemestreAndStatus(
            Long docenteId, DiaSemana dia, LocalTime horarioInicio, LocalTime horarioFim,
            String semestre, Status status);
}
