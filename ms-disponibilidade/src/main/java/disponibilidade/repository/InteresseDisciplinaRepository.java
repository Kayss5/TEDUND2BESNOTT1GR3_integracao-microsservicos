package disponibilidade.repository;

import disponibilidade.entity.InteresseDisciplina;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InteresseDisciplinaRepository extends JpaRepository<InteresseDisciplina, Long> {
    @Query("""
            select i from InteresseDisciplina i
            where (:semestre is null or i.semestre = :semestre)
              and (:docenteId is null or i.docenteId = :docenteId)
            order by i.prioridade asc
            """)
    List<InteresseDisciplina> buscar(
            @Param("semestre") String semestre,
            @Param("docenteId") Long docenteId);

    boolean existsByDisciplinaIdAndSemestreAndDocenteId(
            Long disciplinaId, String semestre, Long docenteId);
}
