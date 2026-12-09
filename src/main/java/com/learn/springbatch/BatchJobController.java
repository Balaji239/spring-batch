package com.learn.springbatch;

import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.InvalidJobParametersException;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.*;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

@RestController
@RequestMapping("/jobs")
@Slf4j
public class BatchJobController {

    private final JobOperator jobOperator;
    private final JobRepository jobRepository;
    private final Job personDataImportJob;
    private final Job orderReportJob;

    public BatchJobController(JobOperator jobOperator,
                              JobRepository jobRepository,
                              @Qualifier("importPersonDataJob") Job personDataImportJob,
                              @Qualifier("orderReportJob") Job orderReportJob) {
        this.jobOperator = jobOperator;
        this.jobRepository = jobRepository;
        this.personDataImportJob = personDataImportJob;
        this.orderReportJob = orderReportJob;
    }

    @PostMapping("/person/start")
    public ResponseEntity<Object> startPersonImport() {
        JobParameters params = new JobParametersBuilder()
                .addLong("startedAt", System.currentTimeMillis())
                .toJobParameters();
        return launch(personDataImportJob, params);
    }

    @PostMapping("/orderReport/start")
    public ResponseEntity<Object> startOrderReport(@RequestParam String reportDate, @RequestParam String runId) {
        try {
            LocalDate.parse(reportDate);
        }
        catch (DateTimeParseException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "reportDate must look like 2026-12-06"));
        }
        JobParameters params = new JobParametersBuilder()
                .addString("reportDate", reportDate)
                .addString("run", runId)
                .toJobParameters();
        return launch(orderReportJob, params);
    }

    @GetMapping("/executions/{id}")
    public ResponseEntity<Object> status(@PathVariable Long id) {
        JobExecution execution = jobRepository.getJobExecution(id);
        return execution == null
                ? ResponseEntity.notFound().build()
                : ResponseEntity.ok(info(execution));
    }

    private ResponseEntity<Object> launch(Job job, JobParameters params) {
        try {
            JobExecution execution = jobOperator.run(job, params);
            return ResponseEntity.accepted().body(info(execution));
        }
        catch (JobExecutionAlreadyRunningException | JobInstanceAlreadyCompleteException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        }
        catch (InvalidJobParametersException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
        catch (JobRestartException e) {
            log.error("Could not restart job {}", job.getName(), e);
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    private ExecutionInfo info(JobExecution e) {
        return new ExecutionInfo(e.getId(), e.getStatus().toString(), e.getExitStatus().getExitCode());
    }

    record ExecutionInfo(Long executionId, String status, String exitCode) {}
}
