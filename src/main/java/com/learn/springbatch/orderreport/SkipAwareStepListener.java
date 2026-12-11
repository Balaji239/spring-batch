package com.learn.springbatch.orderreport;

import org.jspecify.annotations.Nullable;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.stereotype.Component;

@Component
public class SkipAwareStepListener implements StepExecutionListener {

    @Override
    public @Nullable ExitStatus afterStep(StepExecution stepExecution) {
        String exitCode = stepExecution.getExitStatus().getExitCode();
        if(!ExitStatus.FAILED.getExitCode().equals(exitCode)
                && stepExecution.getSkipCount() > 0) {
            return new ExitStatus("COMPLETED_WITH_SKIPS");
        }
        return null;  // null leaves the exit status unchanged
    }
}
