package com.charan.pipelineops.service;
import com.charan.pipelineops.domain.*;
import com.charan.pipelineops.dto.Dtos.*;
import com.charan.pipelineops.repository.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
@Service
public class JobRunService {
    private final JobRunRepository runs; private final PipelineService pipelines;
    private final AuditService audit; private final SimulationService simulation; private final SseService sse;
    public JobRunService(JobRunRepository runs,PipelineService pipelines,AuditService audit,
            SimulationService simulation,SseService sse){
        this.runs=runs;this.pipelines=pipelines;this.audit=audit;this.simulation=simulation;this.sse=sse;}
    @Transactional public JobRunResponse trigger(Long pipelineId,boolean simulateFailure,String actor){
        Pipeline p=pipelines.require(pipelineId);
        if(!p.isEnabled()) throw new ApiExceptions.Conflict("Pipeline is disabled: "+p.getName());
        JobRun run=runs.save(new JobRun(p,actor,simulateFailure));
        audit.record(actor,"RUN_TRIGGERED","JobRun",run.getId(),
            "Triggered run for pipeline "+p.getName()+(simulateFailure?" (simulated failure)":""));
        JobRunResponse response=JobRunResponse.from(run);
        // Start simulation only after the QUEUED row commits, so the async thread can see it.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
            @Override public void afterCommit(){sse.broadcast("run",response);simulation.execute(run.getId());}
        });
        return response;
    }
    @Transactional(readOnly=true) public Page<JobRunResponse> list(Long pipelineId,String status,Pageable pageable){
        Page<JobRun> page;
        if(pipelineId!=null) page=runs.findByPipelineId(pipelineId,pageable);
        else if(status!=null&&!status.isBlank()){
            try{page=runs.findByStatus(RunStatus.valueOf(status.toUpperCase()),pageable);}
            catch(IllegalArgumentException e){throw new ApiExceptions.Conflict("Unknown run status: "+status);}
        } else page=runs.findAll(pageable);
        return page.map(JobRunResponse::from);
    }
    @Transactional(readOnly=true) public JobRunResponse get(Long id){
        return runs.findById(id).map(JobRunResponse::from)
            .orElseThrow(()->new ApiExceptions.NotFound("Job run not found: "+id));}
}
