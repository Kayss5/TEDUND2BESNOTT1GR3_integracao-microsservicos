package com.arq_software_project.auditoria_service.repository;
import com.arq_software_project.auditoria_service.model.Auditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface AuditoriaRepository extends JpaRepository<Auditoria,Long>, JpaSpecificationExecutor<Auditoria> {}
