package com.roti.ledger.settings;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Current price of one roti and how many rotis 1 kg of flour gives. Used as defaults for new entries. */
public record Settings(
        @NotNull @DecimalMin("0.00") @DecimalMax("10000.00") BigDecimal pricePerRoti,
        @NotNull @Min(1) @Max(200) Integer rotisPerKg) {
}
