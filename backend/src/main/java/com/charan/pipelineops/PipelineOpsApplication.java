package com.charan.pipelineops;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class PipelineOpsApplication {
    public static void main(String[] args) {
        SpringApplication.run(PipelineOpsApplication.class, args);
    }
}
