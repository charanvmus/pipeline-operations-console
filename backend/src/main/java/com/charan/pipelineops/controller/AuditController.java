package com.charan.pipelineops.controller;
import com.charan.pipelineops.dto.Dtos.*;
import com.charan.pipelineops.repository.AuditLogRepository;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/audit")
public class AuditController {
    private final AuditLogRepository audit;
    public AuditController(AuditLogRepository audit){this.audit=audit;}
    @GetMapping @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public PageResponse<AuditLogResponse> list(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size){
        return PageResponse.of(audit.findAll(PageRequest.of(page,Math.min(size,100),
            Sort.by(Sort.Direction.DESC,"createdAt"))).map(AuditLogResponse::from));}
}
