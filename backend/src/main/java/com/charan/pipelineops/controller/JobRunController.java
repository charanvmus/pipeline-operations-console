package com.charan.pipelineops.controller;
import com.charan.pipelineops.dto.Dtos.*;
import com.charan.pipelineops.service.*;
import org.springframework.data.domain.*;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
@RestController @RequestMapping("/api/runs")
public class JobRunController {
    private final JobRunService runs; private final SseService sse;
    public JobRunController(JobRunService runs,SseService sse){this.runs=runs;this.sse=sse;}
    @GetMapping public PageResponse<JobRunResponse> list(
            @RequestParam(required=false) Long pipelineId,@RequestParam(required=false) String status,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
        return PageResponse.of(runs.list(pipelineId,status,
            PageRequest.of(page,Math.min(size,100),Sort.by(Sort.Direction.DESC,"createdAt"))));}
    @GetMapping("/{id}") public JobRunResponse get(@PathVariable Long id){return runs.get(id);}
    /** Server-Sent Events stream of run updates. Clients send the JWT in the Authorization header (fetch streaming). */
    @GetMapping(value="/stream",produces=MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(){return sse.subscribe();}
}
