package com.roti.ledger.customer;

import com.roti.ledger.common.ApiException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerRepository customers;

    public CustomerController(CustomerRepository customers) {
        this.customers = customers;
    }

    @GetMapping
    public List<CustomerSummary> list(@RequestParam(required = false) String search) {
        return customers.findAll(search);
    }

    @GetMapping("/{id}")
    public CustomerSummary get(@PathVariable long id) {
        return customers.findById(id).orElseThrow(() -> ApiException.notFound("Customer"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerSummary create(@Valid @RequestBody CustomerRequest body) {
        CustomerRequest c = body.clean();
        if (customers.phoneTaken(c.phone(), null)) {
            throw ApiException.conflict("PHONE_EXISTS", "A customer with this phone number already exists");
        }
        return get(customers.insert(c));
    }

    @PutMapping("/{id}")
    public CustomerSummary update(@PathVariable long id, @Valid @RequestBody CustomerRequest body) {
        CustomerRequest c = body.clean();
        if (customers.phoneTaken(c.phone(), id)) {
            throw ApiException.conflict("PHONE_EXISTS", "Another customer already has this phone number");
        }
        if (customers.update(id, c) == 0) {
            throw ApiException.notFound("Customer");
        }
        return get(id);
    }

    /** Money history is never thrown away by accident: a customer with any entries cannot be deleted. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        if (!customers.exists(id)) {
            throw ApiException.notFound("Customer");
        }
        if (customers.hasHistory(id)) {
            throw ApiException.conflict("HAS_HISTORY",
                    "This customer has entries. Delete their intakes, rotis and payments first.");
        }
        customers.delete(id);
    }
}
