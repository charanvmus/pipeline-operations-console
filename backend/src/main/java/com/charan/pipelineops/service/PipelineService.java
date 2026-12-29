package com.charan.pipelineops.service;
import com.charan.pipelineops.domain.Pipeline;
import com.charan.pipelineops.dto.Dtos.*;
import com.charan.pipelineops.repository.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class PipelineService {
    private final PipelineRepository pipelines; private final JobRunRepository runs; private final AuditService audit;
    public PipelineService(PipelineRepository pipelines,JobRunRepository runs,AuditService audit){
        this.pipelines=pipelines;this.runs=runs;this.audit=audit;}
    @Transactional(readOnly=true) public Page<PipelineResponse> list(Pageable pageable){
        return pipelines.findAll(pageable).map(PipelineResponse::from);}
    @Transactional(readOnly=true) public PipelineResponse get(Long id){return PipelineResponse.from(require(id));}
    @Transactional public PipelineResponse create(PipelineRequest req,String actor){
        if(pipelines.existsByNameIgnoreCase(req.name())) throw new ApiExceptions.Conflict("Pipeline name already exists: "+req.name());
        Pipeline p=pipelines.save(new Pipeline(req.name(),req.description(),req.sourceSystem(),req.targetSystem(),
            req.scheduleCron(),req.owner(),req.enabled()));
        audit.record(actor,"PIPELINE_CREATED","Pipeline",p.getId(),"Created pipeline "+p.getName());
        return PipelineResponse.from(p);
    }
    @Transactional public PipelineResponse update(Long id,PipelineRequest req,String actor){
        Pipeline p=require(id);
        if(pipelines.existsByNameIgnoreCaseAndIdNot(req.name(),id)) throw new ApiExceptions.Conflict("Pipeline name already exists: "+req.name());
        p.update(req.name(),req.description(),req.sourceSystem(),req.targetSystem(),req.scheduleCron(),req.owner(),req.enabled());
        pipelines.save(p);
        audit.record(actor,"PIPELINE_UPDATED","Pipeline",p.getId(),"Updated pipeline "+p.getName());
        return PipelineResponse.from(p);
    }
    @Transactional public void delete(Long id,String actor){
        Pipeline p=require(id);
        if(runs.findByPipelineId(id,PageRequest.of(0,1)).hasContent())
            throw new ApiExceptions.Conflict("Pipeline has job runs and cannot be deleted; disable it instead");
        pipelines.delete(p);
        audit.record(actor,"PIPELINE_DELETED","Pipeline",id,"Deleted pipeline "+p.getName());
    }
    @Transactional(readOnly=true) public StatusResponse status(){
        long total=pipelines.count();
        long enabled=pipelines.findAll().stream().filter(Pipeline::isEnabled).count();
        return new StatusResponse(total,enabled,
            runs.countByStatus(com.charan.pipelineops.domain.RunStatus.QUEUED),
            runs.countByStatus(com.charan.pipelineops.domain.RunStatus.RUNNING),
            runs.countByStatus(com.charan.pipelineops.domain.RunStatus.SUCCEEDED),
            runs.countByStatus(com.charan.pipelineops.domain.RunStatus.FAILED));
    }
    Pipeline require(Long id){return pipelines.findById(id)
        .orElseThrow(()->new ApiExceptions.NotFound("Pipeline not found: "+id));}
}
