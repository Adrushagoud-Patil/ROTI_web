package com.roti.ledger.delivery;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Rotis handed to the customer. price_per_roti is optional: when missing, the price in settings is used.
 * The amount is never sent by the browser; the server calculates it.
 */
public record DeliveryRequest(
        @NotNull @Positive Long customerId,
        @NotNull @Min(1) @Max(100000) Integer rotisCount,
        @DecimalMin("0.00") @DecimalMax("10000.00") BigDecimal pricePerRoti,
        @PastOrPresent LocalDate deliveredOn,
        @Size(max = 300) String notes) {
}
