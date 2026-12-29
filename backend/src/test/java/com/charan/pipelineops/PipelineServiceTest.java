package com.charan.pipelineops;
import com.charan.pipelineops.domain.Pipeline;
import com.charan.pipelineops.dto.Dtos.PipelineRequest;
import com.charan.pipelineops.repository.*;
import com.charan.pipelineops.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class PipelineServiceTest {
    @Mock PipelineRepository pipelines; @Mock JobRunRepository runs; @Mock AuditService audit;
    @InjectMocks PipelineService service;
    private PipelineRequest req(String name){
        return new PipelineRequest(name,"desc","src","tgt","0 2 * * *","owner",true);}
    @Test void createSavesAndAudits(){
        when(pipelines.existsByNameIgnoreCase("p1")).thenReturn(false);
        when(pipelines.save(any(Pipeline.class))).thenAnswer(i->i.getArgument(0));
        var res=service.create(req("p1"),"operator");
        assertEquals("p1",res.name());
        verify(audit).record(eq("operator"),eq("PIPELINE_CREATED"),eq("Pipeline"),any(),contains("p1"));
    }
    @Test void duplicateNameConflicts(){
        when(pipelines.existsByNameIgnoreCase("p1")).thenReturn(true);
        assertThrows(ApiExceptions.Conflict.class,()->service.create(req("p1"),"operator"));
        verify(pipelines,never()).save(any());
    }
    @Test void missingPipelineIsNotFound(){
        when(pipelines.findById(99L)).thenReturn(java.util.Optional.empty());
        assertThrows(ApiExceptions.NotFound.class,()->service.get(99L));
    }
}
