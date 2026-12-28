package com.roti.ledger.customer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body for creating or editing a customer. */
public record CustomerRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{10,13}$", message = "must be 10 to 13 digits") String phone,
        @Size(max = 300) String address,
        @Size(max = 500) String notes) {

    /** Trim spaces so "  Ravi " and "Ravi" are the same name. */
    public CustomerRequest clean() {
        return new CustomerRequest(name.trim(), phone.trim(), blankToNull(address), blankToNull(notes));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
