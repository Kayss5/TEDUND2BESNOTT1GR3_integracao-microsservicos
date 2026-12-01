package com.arq_software_project.docente.repository;

import com.arq_software_project.docente.entity.Docente;
import com.arq_software_project.docente.entity.enums.StatusCadastro;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DocenteRepository extends JpaRepository<Docente, Long> {

    List<Docente> findAllByStatus(StatusCadastro status, Sort sort);

    List<Docente> findAllByIdIn(Collection<Long> ids, Sort sort);

    boolean existsByCentroAcademicoId(Long centroAcademicoId);

    Optional<Docente> findByMatriculaIgnoreCase(String matricula);

    boolean existsByMatriculaIgnoreCase(String matricula);

    boolean existsByMatriculaIgnoreCaseAndIdNot(String matricula, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
