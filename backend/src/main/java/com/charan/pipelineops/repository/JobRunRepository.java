package com.charan.pipelineops.repository;
import com.charan.pipelineops.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface JobRunRepository extends JpaRepository<JobRun, Long> {
    org.springframework.data.domain.Page<JobRun> findByPipelineId(Long pipelineId, org.springframework.data.domain.Pageable pageable);
    org.springframework.data.domain.Page<JobRun> findByStatus(RunStatus status, org.springframework.data.domain.Pageable pageable);
    long countByStatus(RunStatus status);
}
