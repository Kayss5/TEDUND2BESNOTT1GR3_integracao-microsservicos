package com.arq_software_project.seguranca.repository;

import com.arq_software_project.seguranca.entity.Credencial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CredencialRepository extends JpaRepository<Credencial, Long> {

    // RF001: o login é pela matrícula
    Optional<Credencial> findByMatriculaIgnoreCase(String matricula);

    boolean existsByMatriculaIgnoreCaseAndDocenteIdNot(String matricula, Long docenteId);

    boolean existsByEmailIgnoreCaseAndDocenteIdNot(String email, Long docenteId);
}
