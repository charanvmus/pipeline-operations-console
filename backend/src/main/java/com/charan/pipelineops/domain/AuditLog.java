package com.charan.pipelineops.domain;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="audit_logs")
public class AuditLog {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, length=80) private String actor;
    @Column(nullable=false, length=60) private String action;
    @Column(name="entity_type", nullable=false, length=60) private String entityType;
    @Column(name="entity_id", length=80) private String entityId;
    @Column(length=1000) private String details;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected AuditLog(){}
    public AuditLog(String actor,String action,String entityType,String entityId,String details){
        this.actor=actor;this.action=action;this.entityType=entityType;this.entityId=entityId;this.details=details;this.createdAt=Instant.now();
    }
    public Long getId(){return id;} public String getActor(){return actor;} public String getAction(){return action;}
    public String getEntityType(){return entityType;} public String getEntityId(){return entityId;}
    public String getDetails(){return details;} public Instant getCreatedAt(){return createdAt;}
}
