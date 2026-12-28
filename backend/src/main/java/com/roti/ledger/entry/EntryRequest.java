package com.roti.ledger.entry;

import com.roti.ledger.customer.CustomerRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One visit by a customer: any mix of flour given, rotis provided and money paid.
 * Each part is optional, but at least one must be filled.
 * The customer is either an existing one (customer_id) or a new one typed into the same form (new_customer).
 */
public record EntryRequest(
        @Positive Long customerId,
        @Valid CustomerRequest newCustomer,
        @PastOrPresent LocalDate date,
        @Size(max = 300) String notes,
        // Flour intake card
        @DecimalMin("0.01") @DecimalMax("1000.00") BigDecimal flourKg,
        // Rotis provided card
        @Min(1) @Max(100000) Integer rotisCount,
        @DecimalMin("0.00") @DecimalMax("10000.00") BigDecimal pricePerRoti,
        // Payment card
        @DecimalMin("0.01") @DecimalMax("10000000.00") BigDecimal paymentAmount,
        @Pattern(regexp = "CASH|UPI|OTHER", message = "must be CASH, UPI or OTHER") String paymentMode,
        @Pattern(regexp = "ADVANCE|BALANCE", message = "must be ADVANCE or BALANCE") String paymentKind) {

    public boolean isEmpty() {
        return flourKg == null && rotisCount == null && paymentAmount == null;
    }
}
