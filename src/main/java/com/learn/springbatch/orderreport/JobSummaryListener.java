package com.learn.springbatch.orderreport;

import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class JobSummaryListener implements JobExecutionListener {

    @Override
    public void beforeJob(JobExecution jobExecution) {
        log.info("Starting Job. name: {}, params: {}",
                jobExecution.getJobInstance().getJobName(), jobExecution.getJobParameters());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        log.info("Job finished with status {}", jobExecution.getStatus());
        for (StepExecution s : jobExecution.getStepExecutions()) {
            log.info("  {}: status={} read={} filtered={} skipped={} written={}",
                    s.getStepName(), s.getStatus(), s.getReadCount(), s.getFilterCount(),
                    s.getSkipCount(), s.getWriteCount());
        }
    }
}
