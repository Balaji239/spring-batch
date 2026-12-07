package com.learn.springbatch.orderreport;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReportRow(
    String orderNumber,
    String customerName,
    LocalDate orderDate,
    int quantity,
    BigDecimal unitPrice,
    BigDecimal lineTotal
) {}
