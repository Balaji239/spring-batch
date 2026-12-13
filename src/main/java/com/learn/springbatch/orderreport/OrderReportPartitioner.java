package com.learn.springbatch.orderreport;

import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.partition.Partitioner;
import org.springframework.batch.infrastructure.item.ExecutionContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class OrderReportPartitioner {

    @Bean
    @StepScope
    Partitioner orderRangePartitioner(JdbcTemplate jdbc,
                                      @Value("#{jobParameters['reportDate']}") String reportDate) {

        return gridSize -> {
            LocalDate date = LocalDate.parse(reportDate);
            Long min = jdbc.queryForObject("SELECT min(id) FROM orders WHERE order_date = ? AND reported = FALSE", Long.class, date);
            Long max = jdbc.queryForObject("SELECT max(id) FROM orders WHERE order_date = ? AND reported = FALSE", Long.class, date);

            Map<String, ExecutionContext> partitions = new LinkedHashMap<>();
            if (min == null) {
                return partitions;                       // nothing to report
            }
            long size = (max - min) / gridSize + 1;
            for(int i=0; i< gridSize; i++) {
                long from = min + i * size;
                long to = Math.min(from + size - 1, max);
                ExecutionContext ctx = new ExecutionContext();
                ctx.putInt("partition", i);
                ctx.putLong("minId", from);
                ctx.putLong("maxId", to);

                partitions.put("partition-" + i, ctx);

                if (to >= max) {
                    break;
                }
            }
            return partitions;
        };
    }
}
