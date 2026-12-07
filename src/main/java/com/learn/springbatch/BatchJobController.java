package com.learn.springbatch;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.InvalidJobParametersException;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/jobs")
public class BatchJobController {

    private final JobOperator jobOperator;
    private Job personDataImportJob;
    private Job orderReportJob;

    public BatchJobController(JobOperator jobOperator,
                              @Qualifier("importPersonDataJob") Job personDataImportJob,
                              @Qualifier("orderReportJob") Job orderReportJob) {
        this.jobOperator = jobOperator;
        this.personDataImportJob = personDataImportJob;
        this.orderReportJob = orderReportJob;
    }

    @PostMapping("/person/start")
    public String launchJob() {
        JobParameters jobParameters = new JobParametersBuilder()
                .addLong("startedAt", System.currentTimeMillis())
                .toJobParameters();

        try {
            JobExecution jobExecution = jobOperator.run(personDataImportJob, jobParameters);
            return jobExecution.getStatus().toString();
        }
        catch (JobExecutionAlreadyRunningException | JobRestartException
               | JobInstanceAlreadyCompleteException | InvalidJobParametersException e) {
            e.printStackTrace();
            return "Job failed with exception: " + e.getMessage();
        }
    }

    @PostMapping("/orderReport/start")
    public String orderReportJob() {
        JobParameters jobParameters = new JobParametersBuilder()
                .addString("reportDate", "2026-12-06")
                .addString("run", "2")
                .toJobParameters();

        try {
            JobExecution jobExecution = jobOperator.run(orderReportJob, jobParameters);
            return jobExecution.getStatus().toString();
        }
        catch (JobExecutionAlreadyRunningException | JobRestartException
               | JobInstanceAlreadyCompleteException | InvalidJobParametersException e) {
            e.printStackTrace();
            return "Job failed with exception: " + e.getMessage();
        }
    }
}
