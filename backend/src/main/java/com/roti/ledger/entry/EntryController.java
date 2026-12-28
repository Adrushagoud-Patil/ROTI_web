package com.roti.ledger.entry;

import com.roti.ledger.customer.CustomerController;
import com.roti.ledger.customer.CustomerSummary;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EntryController {

    private final EntryService entries;
    private final CustomerController customers;

    public EntryController(EntryService entries, CustomerController customers) {
        this.entries = entries;
        this.customers = customers;
    }

    /** Saves the New Entry form and returns the customer's updated totals. */
    @PostMapping("/api/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerSummary save(@Valid @RequestBody EntryRequest body) {
        return customers.get(entries.save(body));
    }
}
