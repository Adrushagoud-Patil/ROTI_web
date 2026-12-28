package com.roti.ledger.payment;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentRequest(
        @NotNull @Positive Long customerId,
        @NotNull @DecimalMin("0.01") @DecimalMax("10000000.00") BigDecimal amount,
        @Pattern(regexp = "CASH|UPI|OTHER", message = "must be CASH, UPI or OTHER") String mode,
        @Pattern(regexp = "ADVANCE|BALANCE", message = "must be ADVANCE or BALANCE") String kind,
        @PastOrPresent LocalDate paidOn,
        @Size(max = 300) String notes) {
}
