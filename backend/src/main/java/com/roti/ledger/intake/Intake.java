package com.roti.ledger.intake;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Intake(
        long id,
        long customerId,
        String customerName,
        LocalDate entryDate,
        BigDecimal flourKg,
        int rotisExpected,
        String notes) {
}
