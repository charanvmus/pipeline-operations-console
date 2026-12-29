package com.charan.pipelineops.controller;
import com.charan.pipelineops.dto.Dtos.*;
import com.charan.pipelineops.service.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/pipelines")
public class PipelineController {
    private final PipelineService pipelines; private final JobRunService runs;
    public PipelineController(PipelineService pipelines,JobRunService runs){this.pipelines=pipelines;this.runs=runs;}
    @GetMapping public PageResponse<PipelineResponse> list(
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
        return PageResponse.of(pipelines.list(PageRequest.of(page,Math.min(size,100),Sort.by("name"))));}
    @GetMapping("/status") public StatusResponse status(){return pipelines.status();}
    @GetMapping("/{id}") public PipelineResponse get(@PathVariable Long id){return pipelines.get(id);}
    @PostMapping @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<PipelineResponse> create(@Valid @RequestBody PipelineRequest req,Authentication auth){
        return ResponseEntity.status(HttpStatus.CREATED).body(pipelines.create(req,auth.getName()));}
    @PutMapping("/{id}") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public PipelineResponse update(@PathVariable Long id,@Valid @RequestBody PipelineRequest req,Authentication auth){
        return pipelines.update(id,req,auth.getName());}
    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id,Authentication auth){
        pipelines.delete(id,auth.getName());return ResponseEntity.noContent().build();}
    @PostMapping("/{id}/runs") @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ResponseEntity<JobRunResponse> trigger(@PathVariable Long id,
            @RequestBody(required=false) TriggerRunRequest req,Authentication auth){
        boolean fail=req!=null&&req.simulateFailure();
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(runs.trigger(id,fail,auth.getName()));}
}
