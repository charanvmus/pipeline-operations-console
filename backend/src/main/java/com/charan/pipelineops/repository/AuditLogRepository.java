package com.charan.pipelineops.repository;
import com.charan.pipelineops.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
