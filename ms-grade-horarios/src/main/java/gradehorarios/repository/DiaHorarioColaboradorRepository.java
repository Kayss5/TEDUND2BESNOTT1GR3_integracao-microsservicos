package gradehorarios.repository;

import gradehorarios.entity.DiaHorarioColaborador;
import gradehorarios.enums.DiaSemana;
import gradehorarios.enums.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DiaHorarioColaboradorRepository extends JpaRepository<DiaHorarioColaborador, Long> {

    @Query("""
            select d from DiaHorarioColaborador d
            where (:semestre is null or d.semestre = :semestre)
              and (:dia is null or d.dia = :dia)
              and (:status is null or d.status = :status)
            """)
    List<DiaHorarioColaborador> buscar(
            @Param("semestre") String semestre,
            @Param("dia") DiaSemana dia,
            @Param("status") Status status);

    List<DiaHorarioColaborador> findAllBySemestreAndDiaAndStatus(String semestre, DiaSemana dia, Status status);
}
