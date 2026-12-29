package com.charan.pipelineops;
import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("dev")
@TestPropertySource(properties={"app.simulation.step-delay-ms=10"})
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    private final ObjectMapper json=new ObjectMapper();
    private String login(String u,String p) throws Exception {
        String body=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\""+u+"\",\"password\":\""+p+"\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asText();
    }
    private String pipelineJson(String name){
        return "{\"name\":\""+name+"\",\"description\":\"d\",\"sourceSystem\":\"api\","
            +"\"targetSystem\":\"lakehouse\",\"scheduleCron\":\"0 2 * * *\",\"owner\":\"team\",\"enabled\":true}";
    }
    @Test void unauthenticatedRequestIs401() throws Exception {
        mvc.perform(get("/api/pipelines")).andExpect(status().isUnauthorized());
    }
    @Test void badLoginIs401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
            .andExpect(status().isUnauthorized());
    }
    @Test void viewerCannotCreatePipeline() throws Exception {
        String token=login("viewer","viewer123");
        mvc.perform(post("/api/pipelines").header("Authorization","Bearer "+token)
            .contentType(MediaType.APPLICATION_JSON).content(pipelineJson("viewer_attempt")))
            .andExpect(status().isForbidden());
    }
    @Test void validationErrorReturnsFieldErrors() throws Exception {
        String token=login("operator","operator123");
        String body=mvc.perform(post("/api/pipelines").header("Authorization","Bearer "+token)
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
            .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();
        assertTrue(body.contains("fieldErrors"));
    }
    @Test void fullFlowCreateTriggerRunSucceedsAndAudits() throws Exception {
        String token=login("operator","operator123");
        String name="integration_pipeline_"+System.nanoTime();
        String created=mvc.perform(post("/api/pipelines").header("Authorization","Bearer "+token)
            .contentType(MediaType.APPLICATION_JSON).content(pipelineJson(name)))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long pipelineId=json.readTree(created).get("id").asLong();
        String triggered=mvc.perform(post("/api/pipelines/"+pipelineId+"/runs")
            .header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON)
            .content("{\"simulateFailure\":false}"))
            .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        long runId=json.readTree(triggered).get("id").asLong();
        String status="";
        for(int i=0;i<50;i++){
            String run=mvc.perform(get("/api/runs/"+runId).header("Authorization","Bearer "+token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            status=json.readTree(run).get("status").asText();
            if(status.equals("SUCCEEDED")||status.equals("FAILED")) break;
            Thread.sleep(100);
        }
        assertEquals("SUCCEEDED",status);
        String audit=mvc.perform(get("/api/audit?size=50").header("Authorization","Bearer "+token))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(audit.contains("RUN_TRIGGERED"));
        assertTrue(audit.contains("PIPELINE_CREATED"));
        String list=mvc.perform(get("/api/pipelines?page=0&size=5").header("Authorization","Bearer "+token))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode page=json.readTree(list);
        assertTrue(page.get("totalElements").asLong()>=1);
        assertTrue(page.get("content").size()<=5);
    }
    @Test void simulatedFailureEndsFailed() throws Exception {
        String token=login("admin","admin123");
        String name="failing_pipeline_"+System.nanoTime();
        String created=mvc.perform(post("/api/pipelines").header("Authorization","Bearer "+token)
            .contentType(MediaType.APPLICATION_JSON).content(pipelineJson(name)))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long pipelineId=json.readTree(created).get("id").asLong();
        String triggered=mvc.perform(post("/api/pipelines/"+pipelineId+"/runs")
            .header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON)
            .content("{\"simulateFailure\":true}"))
            .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        long runId=json.readTree(triggered).get("id").asLong();
        String status="";
        for(int i=0;i<50;i++){
            String run=mvc.perform(get("/api/runs/"+runId).header("Authorization","Bearer "+token))
                .andReturn().getResponse().getContentAsString();
            status=json.readTree(run).get("status").asText();
            if(status.equals("FAILED")||status.equals("SUCCEEDED")) break;
            Thread.sleep(100);
        }
        assertEquals("FAILED",status);
    }
}
