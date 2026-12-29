package com.charan.pipelineops;
import com.charan.pipelineops.domain.Pipeline;
import com.charan.pipelineops.repository.PipelineRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;
import static org.junit.jupiter.api.Assertions.*;
@DataJpaTest
@TestPropertySource(properties={"spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop"})
class PipelineRepositoryTest {
    @Autowired PipelineRepository pipelines;
    @Test void savesAndFindsByNameCaseInsensitively(){
        pipelines.save(new Pipeline("Orders","d","api","lakehouse","0 2 * * *","owner",true));
        assertTrue(pipelines.existsByNameIgnoreCase("orders"));
        assertEquals(1,pipelines.count());
    }
}
