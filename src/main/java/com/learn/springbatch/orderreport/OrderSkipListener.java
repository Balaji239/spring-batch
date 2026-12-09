package com.learn.springbatch.orderreport;

import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.listener.SkipListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class OrderSkipListener implements SkipListener<OrderRecord, ReportRow> {

    @Override
    public void onSkipInProcess(OrderRecord item, Throwable t) {
        log.warn("Skipped order {}: {}", item.orderNumber(), t.getMessage());
    }
}
