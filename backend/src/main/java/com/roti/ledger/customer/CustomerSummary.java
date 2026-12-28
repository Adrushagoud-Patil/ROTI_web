package com.roti.ledger.customer;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * A customer with their running totals.
 * rotis_remaining = rotis_expected - rotis_provided (rotis we still owe from their flour).
 * total_paid = advance_paid + balance_paid.
 * pending = total_amount - total_paid. A negative pending means the customer paid in advance.
 */
public record CustomerSummary(
        long id,
        String name,
        String phone,
        String address,
        String notes,
        OffsetDateTime createdAt,
        BigDecimal flourKg,
        long rotisExpected,
        long rotisProvided,
        long rotisRemaining,
        BigDecimal totalAmount,
        BigDecimal advancePaid,
        BigDecimal balancePaid,
        BigDecimal totalPaid,
        BigDecimal pending) {
}
