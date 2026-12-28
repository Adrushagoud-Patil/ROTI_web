package com.roti.ledger.intake;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Customer gave flour. entry_date defaults to today. */
public record IntakeRequest(
        @NotNull @Positive Long customerId,
        @NotNull @DecimalMin("0.01") @DecimalMax("1000.00") BigDecimal flourKg,
        @PastOrPresent LocalDate entryDate,
        @Size(max = 300) String notes) {
}
