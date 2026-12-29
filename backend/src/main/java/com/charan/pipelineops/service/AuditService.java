package com.charan.pipelineops.service;
import com.charan.pipelineops.domain.AuditLog;
import com.charan.pipelineops.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AuditService {
    private final AuditLogRepository repo;
    public AuditService(AuditLogRepository repo){this.repo=repo;}
    @Transactional public void record(String actor,String action,String entityType,Object entityId,String details){
        repo.save(new AuditLog(actor==null?"system":actor,action,entityType,
            entityId==null?null:String.valueOf(entityId),details));
    }
}
