package com.charan.pipelineops.domain;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="job_runs")
public class JobRun {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.EAGER, optional=false) @JoinColumn(name="pipeline_id", nullable=false) private Pipeline pipeline;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private RunStatus status;
    @Column(name="triggered_by", nullable=false, length=80) private String triggeredBy;
    @Column(name="simulate_failure", nullable=false) private boolean simulateFailure;
    @Column(length=1000) private String message;
    @Column(name="log_text", columnDefinition="TEXT") private String logText;
    @Column(name="started_at") private Instant startedAt;
    @Column(name="finished_at") private Instant finishedAt;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected JobRun(){}
    public JobRun(Pipeline pipeline,String triggeredBy,boolean simulateFailure){
        this.pipeline=pipeline;this.triggeredBy=triggeredBy;this.simulateFailure=simulateFailure;
        this.status=RunStatus.QUEUED;this.createdAt=Instant.now();this.logText="Run queued by "+triggeredBy;
        this.message="Queued";
    }
    public void markRunning(){status=RunStatus.RUNNING;startedAt=Instant.now();message="Running";appendLog("Executor picked up run");}
    public void appendLog(String line){logText=(logText==null?"":logText+"\n")+Instant.now()+" "+line;}
    public void succeed(){status=RunStatus.SUCCEEDED;finishedAt=Instant.now();message="Completed successfully";appendLog("Run succeeded");}
    public void fail(String reason){status=RunStatus.FAILED;finishedAt=Instant.now();message=reason;appendLog("Run failed: "+reason);}
    public Long getId(){return id;} public Pipeline getPipeline(){return pipeline;} public RunStatus getStatus(){return status;}
    public String getTriggeredBy(){return triggeredBy;} public boolean isSimulateFailure(){return simulateFailure;}
    public String getMessage(){return message;} public String getLogText(){return logText;}
    public Instant getStartedAt(){return startedAt;} public Instant getFinishedAt(){return finishedAt;} public Instant getCreatedAt(){return createdAt;}
}
