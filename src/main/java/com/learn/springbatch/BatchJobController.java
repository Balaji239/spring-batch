package com.learn.springbatch;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.InvalidJobParametersException;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.*;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/job")
public class BatchJobController {

    private final JobOperator jobOperator;
    private final Job job;

    public BatchJobController(JobOperator jobOperator, Job job) {
        this.jobOperator = jobOperator;
        this.job = job;
    }

    @PostMapping("/start")
    public String launchJob() {
        JobParameters jobParameters = new JobParametersBuilder()
                .addLong("startedAt", System.currentTimeMillis())
                .toJobParameters();

        try {
            JobExecution jobExecution = jobOperator.run(job, jobParameters);
            return jobExecution.getStatus().toString();
        }
        catch (JobExecutionAlreadyRunningException | JobRestartException
               | JobInstanceAlreadyCompleteException | InvalidJobParametersException e) {
            e.printStackTrace();
            return "Job failed with exception: " + e.getMessage();
        }
    }
}
