package com.charan.pipelineops.service;
import com.charan.pipelineops.domain.JobRun;
import com.charan.pipelineops.dto.Dtos.JobRunResponse;
import com.charan.pipelineops.repository.JobRunRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
/** Simulated executor: progresses a run through steps with delays. It does not run Airflow, Databricks, or any real job. */
@Service
public class SimulationService {
    private final JobRunRepository runs; private final SseService sse; private final long stepDelayMs;
    public SimulationService(JobRunRepository runs,SseService sse,
            @Value("${app.simulation.step-delay-ms}") long stepDelayMs){
        this.runs=runs;this.sse=sse;this.stepDelayMs=stepDelayMs;}
    @Async public void execute(Long runId){
        try{
            Thread.sleep(Math.max(0,stepDelayMs/2));
            update(runId,r->r.markRunning());
            String[] steps={"Extracting from source","Validating schema and row counts","Transforming records","Loading to target","Running quality checks"};
            for(int i=0;i<steps.length;i++){
                Thread.sleep(Math.max(0,stepDelayMs));
                String step=steps[i];
                if(i==2 && isSimulateFailure(runId)){
                    update(runId,r->{r.appendLog(step);r.fail("Simulated transform failure (requested at trigger time)");});
                    return;
                }
                update(runId,r->r.appendLog(step+" ... done"));
            }
            update(runId,JobRun::succeed);
        }catch(InterruptedException e){
            Thread.currentThread().interrupt();
            update(runId,r->r.fail("Executor interrupted"));
        }catch(Exception e){
            update(runId,r->r.fail("Executor error: "+e.getMessage()));
        }
    }
    private boolean isSimulateFailure(Long runId){
        return runs.findById(runId).map(JobRun::isSimulateFailure).orElse(false);}
    @Transactional void update(Long runId,java.util.function.Consumer<JobRun> change){
        runs.findById(runId).ifPresent(r->{change.accept(r);runs.save(r);sse.broadcast("run",JobRunResponse.from(r));});
    }
}
