package com.roti.ledger.delivery;

import com.roti.ledger.common.ApiException;
import com.roti.ledger.common.Text;
import com.roti.ledger.customer.CustomerRepository;
import com.roti.ledger.settings.SettingsRepository;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/** Rotis provided: this is where money is charged. amount = rotis x price per roti, worked out on the server. */
@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {

    private final DeliveryRepository deliveries;
    private final CustomerRepository customers;
    private final SettingsRepository settings;

    public DeliveryController(DeliveryRepository deliveries, CustomerRepository customers, SettingsRepository settings) {
        this.deliveries = deliveries;
        this.customers = customers;
        this.settings = settings;
    }

    @GetMapping
    public List<Delivery> list(@RequestParam(name = "customer_id", required = false) Long customerId) {
        return deliveries.find(customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Delivery add(@Valid @RequestBody DeliveryRequest req) {
        if (!customers.exists(req.customerId())) {
            throw ApiException.notFound("Customer");
        }
        BigDecimal price = req.pricePerRoti() != null ? req.pricePerRoti() : settings.get().pricePerRoti();
        BigDecimal amount = amountFor(req.rotisCount(), price);
        LocalDate date = req.deliveredOn() != null ? req.deliveredOn() : LocalDate.now();
        long id = deliveries.insert(new Delivery(0, req.customerId(), null, date, req.rotisCount(), price, amount,
                Text.clean(req.notes())));
        return deliveries.findById(id).orElseThrow();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        if (deliveries.delete(id) == 0) {
            throw ApiException.notFound("Delivery");
        }
    }

    /** amount = rotis x price, rounded to paise. */
    public static BigDecimal amountFor(int rotis, BigDecimal price) {
        return price.multiply(BigDecimal.valueOf(rotis)).setScale(2, RoundingMode.HALF_UP);
    }
}
