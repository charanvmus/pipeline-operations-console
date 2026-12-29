package com.charan.pipelineops.domain;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="pipelines")
public class Pipeline {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=160) private String name;
    @Column(length=1000) private String description;
    @Column(name="source_system", nullable=false, length=120) private String sourceSystem;
    @Column(name="target_system", nullable=false, length=120) private String targetSystem;
    @Column(name="schedule_cron", nullable=false, length=120) private String scheduleCron;
    @Column(nullable=false, length=120) private String owner;
    @Column(nullable=false) private boolean enabled;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected Pipeline(){}
    public Pipeline(String name,String description,String sourceSystem,String targetSystem,String scheduleCron,String owner,boolean enabled){
        this.name=name;this.description=description;this.sourceSystem=sourceSystem;this.targetSystem=targetSystem;
        this.scheduleCron=scheduleCron;this.owner=owner;this.enabled=enabled;
        this.createdAt=Instant.now();this.updatedAt=this.createdAt;
    }
    public void update(String name,String description,String sourceSystem,String targetSystem,String scheduleCron,String owner,boolean enabled){
        this.name=name;this.description=description;this.sourceSystem=sourceSystem;this.targetSystem=targetSystem;
        this.scheduleCron=scheduleCron;this.owner=owner;this.enabled=enabled;this.updatedAt=Instant.now();
    }
    public Long getId(){return id;} public String getName(){return name;} public String getDescription(){return description;}
    public String getSourceSystem(){return sourceSystem;} public String getTargetSystem(){return targetSystem;}
    public String getScheduleCron(){return scheduleCron;} public String getOwner(){return owner;}
    public boolean isEnabled(){return enabled;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
