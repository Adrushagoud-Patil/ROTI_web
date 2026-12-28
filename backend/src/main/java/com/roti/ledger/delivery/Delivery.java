package com.roti.ledger.delivery;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Delivery(
        long id,
        long customerId,
        String customerName,
        LocalDate deliveredOn,
        int rotisCount,
        BigDecimal pricePerRoti,
        BigDecimal amount,
        String notes) {
}
