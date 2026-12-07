package com.learn.springbatch.orderreport;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderRecord(
    Long id,
    String orderNumber,
    String customerName,
    LocalDate orderDate,
    String status,
    Integer quantity,
    BigDecimal unitPrice
) {}
