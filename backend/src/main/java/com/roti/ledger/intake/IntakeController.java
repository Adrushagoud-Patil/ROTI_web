package com.roti.ledger.intake;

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

/** Flour intake: the customer gives us flour. Nothing is charged here; rotis owed go up. */
@RestController
@RequestMapping("/api/intakes")
public class IntakeController {

    private final IntakeRepository intakes;
    private final CustomerRepository customers;
    private final SettingsRepository settings;

    public IntakeController(IntakeRepository intakes, CustomerRepository customers, SettingsRepository settings) {
        this.intakes = intakes;
        this.customers = customers;
        this.settings = settings;
    }

    @GetMapping
    public List<Intake> list(@RequestParam(name = "customer_id", required = false) Long customerId) {
        return intakes.find(customerId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Intake add(@Valid @RequestBody IntakeRequest req) {
        if (!customers.exists(req.customerId())) {
            throw ApiException.notFound("Customer");
        }
        int expected = expectedRotis(req.flourKg(), settings.get().rotisPerKg());
        LocalDate date = req.entryDate() != null ? req.entryDate() : LocalDate.now();
        long id = intakes.insert(new Intake(0, req.customerId(), null, date, req.flourKg(), expected,
                Text.clean(req.notes())));
        return intakes.findById(id).orElseThrow();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        if (intakes.delete(id) == 0) {
            throw ApiException.notFound("Intake");
        }
    }

    /** 2.5 kg x 20 = 50 rotis. Part rotis are rounded down: you cannot hand over half a roti. */
    public static int expectedRotis(BigDecimal flourKg, int rotisPerKg) {
        return flourKg.multiply(BigDecimal.valueOf(rotisPerKg)).setScale(0, RoundingMode.DOWN).intValueExact();
    }
}
