package com.charan.pipelineops.dto;
import com.charan.pipelineops.domain.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
public final class Dtos {
    private Dtos(){}
    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}
    public record LoginResponse(String token, String username, String role, long expiresInMinutes) {}
    public record PipelineRequest(
        @NotBlank @Size(max=160) String name,
        @Size(max=1000) String description,
        @NotBlank @Size(max=120) String sourceSystem,
        @NotBlank @Size(max=120) String targetSystem,
        @NotBlank @Size(max=120) String scheduleCron,
        @NotBlank @Size(max=120) String owner,
        boolean enabled) {}
    public record PipelineResponse(Long id,String name,String description,String sourceSystem,String targetSystem,
        String scheduleCron,String owner,boolean enabled,Instant createdAt,Instant updatedAt) {
        public static PipelineResponse from(Pipeline p){return new PipelineResponse(p.getId(),p.getName(),p.getDescription(),
            p.getSourceSystem(),p.getTargetSystem(),p.getScheduleCron(),p.getOwner(),p.isEnabled(),p.getCreatedAt(),p.getUpdatedAt());}
    }
    public record TriggerRunRequest(boolean simulateFailure) {}
    public record JobRunResponse(Long id,Long pipelineId,String pipelineName,String status,String triggeredBy,
        boolean simulateFailure,String message,String logText,Instant startedAt,Instant finishedAt,Instant createdAt) {
        public static JobRunResponse from(JobRun r){return new JobRunResponse(r.getId(),r.getPipeline().getId(),r.getPipeline().getName(),
            r.getStatus().name(),r.getTriggeredBy(),r.isSimulateFailure(),r.getMessage(),r.getLogText(),
            r.getStartedAt(),r.getFinishedAt(),r.getCreatedAt());}
    }
    public record AuditLogResponse(Long id,String actor,String action,String entityType,String entityId,String details,Instant createdAt) {
        public static AuditLogResponse from(AuditLog a){return new AuditLogResponse(a.getId(),a.getActor(),a.getAction(),
            a.getEntityType(),a.getEntityId(),a.getDetails(),a.getCreatedAt());}
    }
    public record PageResponse<T>(List<T> content,int page,int size,long totalElements,int totalPages) {
        public static <T> PageResponse<T> of(org.springframework.data.domain.Page<T> p){
            return new PageResponse<>(p.getContent(),p.getNumber(),p.getSize(),p.getTotalElements(),p.getTotalPages());}
    }
    public record StatusResponse(long totalPipelines,long enabledPipelines,long queuedRuns,long runningRuns,long succeededRuns,long failedRuns) {}
}
