package com.charan.pipelineops.repository;
import com.charan.pipelineops.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PipelineRepository extends JpaRepository<Pipeline, Long> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
