package com.learn.springbatch.orderreport;

import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.partition.Partitioner;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.skip.LimitCheckingExceptionHierarchySkipPolicy;
import org.springframework.batch.core.step.skip.SkipPolicy;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.database.JdbcPagingItemReader;
import org.springframework.batch.infrastructure.item.database.Order;
import org.springframework.batch.infrastructure.item.database.builder.JdbcPagingItemReaderBuilder;
import org.springframework.batch.infrastructure.item.file.FlatFileItemWriter;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemWriterBuilder;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

@Configuration
@Slf4j
public class OrderReportJobConfig {

    @Bean
    @StepScope
    JdbcPagingItemReader<OrderRecord> orderReader(DataSource dataSource,
                                                  @Value("#{jobParameters['reportDate']}") String reportDate,
                                                  @Value("#{stepExecutionContext['minId']}") Long minId,
                                                  @Value("#{stepExecutionContext['maxId']}") Long maxId) throws Exception {

        return new JdbcPagingItemReaderBuilder<OrderRecord>()
                .name("orderReader")
                .dataSource(dataSource)
                .selectClause("SELECT id, order_number, customer_name, order_date, status, quantity, unit_price")
                .fromClause("FROM orders")
                .whereClause("WHERE order_date = :reportDate AND reported = FALSE AND id BETWEEN :minId AND :maxId")
                .parameterValues(Map.of("reportDate", LocalDate.parse(reportDate),
                                        "minId", minId, "maxId", maxId))
                .sortKeys(Map.of("id", Order.ASCENDING))
                .pageSize(1000)
                .rowMapper((rs, rowNum) -> new OrderRecord(
                        rs.getLong("id"),
                        rs.getString("order_number"),
                        rs.getString("customer_name"),
                        rs.getObject("order_date", LocalDate.class),
                        rs.getString("status"),
                        rs.getObject("quantity", Integer.class),
                        rs.getBigDecimal("unit_price")))
                .build();
    }

    @Bean
    ItemProcessor<OrderRecord, ReportRow> reportProcessor(CreditCheckService creditCheckService) {
        return order -> {
            if("CANCELLED".equals(order.status())) {
                return null;    // null filters the item out
            }
            if (order.quantity() == null || order.quantity() <= 0 || order.unitPrice() == null) {
                throw new InvalidOrderException("Bad order " + order.orderNumber()
                        + ": quantity=" + order.quantity() + ", unitPrice=" + order.unitPrice());
            }
            creditCheckService.check(order.orderNumber());
            BigDecimal lineTotal = order.unitPrice().multiply(BigDecimal.valueOf(order.quantity()));
            return new ReportRow(order.orderNumber(), order.customerName(), order.orderDate(),
                    order.quantity(), order.unitPrice(), lineTotal);
        };
    }

    @Bean
    @StepScope
    FlatFileItemWriter<ReportRow> reportWriter(@Value("#{jobParameters['reportDate']}") String reportDate,
                                               @Value("#{stepExecutionContext['partition']}") Integer partition) {
        return new FlatFileItemWriterBuilder<ReportRow>()
                .name("reportWriter")
                .resource(new FileSystemResource("output/order" + "-" + reportDate + "-part" + partition + ".csv"))
                .headerCallback(w -> w.write("order_number,customer,order_date,quantity,unit_price,line_total"))
                .delimited().delimiter(",")
                .fieldExtractor(r -> new Object[]{r.orderNumber(), r.customerName(), r.orderDate(),
                        r.quantity(), r.unitPrice(), r.lineTotal()})
                .build();
    }

    @Bean
    Step orderReportWorkerStep(JobRepository jobRepository, JdbcPagingItemReader<OrderRecord> orderReader,
                         ItemProcessor<OrderRecord, ReportRow> reportProcessor,
                         FlatFileItemWriter<ReportRow> reportWriter,
                         OrderSkipListener orderSkipListener) {

        RetryPolicy retryPolicy = RetryPolicy.builder()
                .maxRetries(3)
                .delay(Duration.ofMillis(500))
                .includes(TransientLookupException.class)
                .build();

        SkipPolicy skipPolicy = new LimitCheckingExceptionHierarchySkipPolicy(
                                Set.of(InvalidOrderException.class), 5);

        return new StepBuilder("orderReportStep", jobRepository)
                .<OrderRecord, ReportRow>chunk(1000)
                .reader(orderReader)
                .processor(reportProcessor)
                .writer(reportWriter)
                .faultTolerant()
                .retryPolicy(retryPolicy)
                .skipPolicy(skipPolicy)
                .listener(orderSkipListener)
                .build();
    }

    @Bean
    Step orderReportStep(JobRepository jobRepository,
                         Partitioner orderRangePartitioner,
                         Step orderReportWorkerStep,
                         SkipAwareStepListener skipAwareListener) {
        SimpleAsyncTaskExecutor executor = new SimpleAsyncTaskExecutor("partition-");
        executor.setConcurrencyLimit(4);

        return new StepBuilder("orderReportStep", jobRepository)
                .partitioner("orderReportWorkerStep", orderRangePartitioner)
                .step(orderReportWorkerStep)
                .gridSize(4)
                .taskExecutor(executor)
                .listener(skipAwareListener)
                .build();
    }

    @Bean
    Step skipNoticeStep(JobRepository jobRepository) {
        return new StepBuilder("skipNoticeStep", jobRepository)
                .tasklet(((contribution, chunkContext) -> {
                    long skipped = contribution.getStepExecution().getJobExecution().getStepExecutions()
                                               .stream()
                                               .filter(s -> s.getStepName().equals("orderReportStep"))
                                               .mapToLong(StepExecution::getSkipCount)
                                               .sum();
                    log.warn("Report finished with {} skipped orders. They stay unreported and need a manual fix.", skipped);
                    return RepeatStatus.FINISHED;
                }))
                .build();
    }

    @Bean("orderReportJob")
    Job orderReportJob(JobRepository jobRepository, Step orderReportStep, Step markReportedStep,
                       JobSummaryListener summaryListener, Step skipNoticeStep) {
        return new JobBuilder("orderReportJob", jobRepository)
                .listener(summaryListener)
                .start(orderReportStep).on("FAILED").fail()
                .from(orderReportStep).on("COMPLETED_WITH_SKIPS").to(skipNoticeStep)
                .from(orderReportStep).on("*").to(markReportedStep)
                .from(skipNoticeStep).on("*").to(markReportedStep)
                .end()
                .build();
    }

    @Bean
    @StepScope
    Tasklet markReportedTasklet(JdbcTemplate jdbcTemplate,
                                @Value("#{jobParameters['reportDate']}")String reportDate) {

        return((contribution, chunkContext) -> {
            int updated = jdbcTemplate.update("""
                    UPDATE orders SET reported = TRUE
                    WHERE order_date = ? AND reported = FALSE
                    AND status <> 'CANCELLED'
                    AND quantity > 0 AND unit_price IS NOT NULL
                    """, LocalDate.parse(reportDate));
            log.info("Marked {} records as reported for {}", updated, reportDate);
            contribution.incrementWriteCount(updated);
            return RepeatStatus.FINISHED;
        });
    }

    @Bean
    Step markReportedStep(JobRepository jobRepository,
                          PlatformTransactionManager transactionManager,
                          Tasklet markReportedTasklet) {
        return new StepBuilder("markReportedStep", jobRepository)
                .tasklet(markReportedTasklet)
                .transactionManager(transactionManager)
                .build();
    }


}
