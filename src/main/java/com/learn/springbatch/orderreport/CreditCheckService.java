package com.learn.springbatch.orderreport;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Slf4j
class CreditCheckService {

    private final Map<String, AtomicInteger> calls = new ConcurrentHashMap<>();

    //void check(String orderNumber) {
    //    int attempt = calls.computeIfAbsent(orderNumber, k -> new AtomicInteger()).incrementAndGet();
    //    log.info("Credit check for {} (call {})", orderNumber, attempt);
    //    if (orderNumber.endsWith("0003") && attempt <= 2) {
    //        throw new TransientLookupException("Credit service unavailable for " + orderNumber);
    //    }
    //}

    void check(String orderNumber) {
        if (!orderNumber.endsWith("-0003")) {
            return;
        }
        int attempt = calls.computeIfAbsent(orderNumber, k -> new AtomicInteger()).incrementAndGet();
        log.info("Credit check for {} (call {})", orderNumber, attempt);
        if (attempt <= 2) {
            throw new TransientLookupException("Credit service unavailable for " + orderNumber);
        }
    }
}