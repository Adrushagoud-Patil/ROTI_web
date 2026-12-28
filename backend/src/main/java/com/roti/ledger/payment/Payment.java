package com.roti.ledger.payment;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One payment plus the customer's running balance at that moment:
 * billToDate    = amount of all rotis provided up to this payment's date
 * paidToDate    = all payments up to and including this one
 * remaining     = billToDate - paidToDate (negative = advance)
 * kind          = ADVANCE (paid before rotis) or BALANCE (paid later towards the remaining amount)
 * The three balance fields are worked out by the database; they are not stored.
 */
public record Payment(
        long id,
        long customerId,
        String customerName,
        LocalDate paidOn,
        BigDecimal amount,
        String mode,
        String kind,
        String notes,
        BigDecimal billToDate,
        BigDecimal paidToDate,
        BigDecimal remaining) {

    /** A new payment before it is saved: balance fields are not known yet. */
    public static Payment toSave(long customerId, LocalDate paidOn, BigDecimal amount, String mode, String kind,
                                 String notes) {
        return new Payment(0, customerId, null, paidOn, amount, mode, kind, notes, null, null, null);
    }
}
