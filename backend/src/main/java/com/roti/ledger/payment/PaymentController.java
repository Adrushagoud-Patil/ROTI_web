package com.roti.ledger.payment;

import com.roti.ledger.common.ApiException;
import com.roti.ledger.common.Text;
import com.roti.ledger.customer.CustomerRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Money received. Paying more than pending is allowed: the extra shows as advance. */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentRepository payments;
    private final CustomerRepository customers;

    public PaymentController(PaymentRepository payments, CustomerRepository customers) {
        this.payments = payments;
        this.customers = customers;
    }

    @GetMapping
    public List<Payment> list(@RequestParam(name = "customer_id", required = false) Long customerId) {
        return payments.find(customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Payment add(@Valid @RequestBody PaymentRequest req) {
        if (!customers.exists(req.customerId())) {
            throw ApiException.notFound("Customer");
        }
        String mode = req.mode() == null ? "CASH" : req.mode();
        LocalDate paidOn = req.paidOn() == null ? LocalDate.now() : req.paidOn();
        long id = payments.insert(Payment.toSave(req.customerId(), paidOn, req.amount(), mode,
                req.kind() == null ? "BALANCE" : req.kind(), Text.clean(req.notes())));
        return payments.findById(id).orElseThrow();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        if (payments.delete(id) == 0) {
            throw ApiException.notFound("Payment");
        }
    }
}
