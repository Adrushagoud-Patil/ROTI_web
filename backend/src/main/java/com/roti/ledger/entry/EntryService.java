package com.roti.ledger.entry;

import com.roti.ledger.common.ApiException;
import com.roti.ledger.common.Text;
import com.roti.ledger.customer.CustomerRepository;
import com.roti.ledger.customer.CustomerRequest;
import com.roti.ledger.delivery.Delivery;
import com.roti.ledger.delivery.DeliveryController;
import com.roti.ledger.delivery.DeliveryRepository;
import com.roti.ledger.intake.Intake;
import com.roti.ledger.intake.IntakeController;
import com.roti.ledger.intake.IntakeRepository;
import com.roti.ledger.payment.Payment;
import com.roti.ledger.payment.PaymentRepository;
import com.roti.ledger.settings.Settings;
import com.roti.ledger.settings.SettingsRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Saves the three cards of the New Entry form. */
@Service
public class EntryService {

    private final CustomerRepository customers;
    private final IntakeRepository intakes;
    private final DeliveryRepository deliveries;
    private final PaymentRepository payments;
    private final SettingsRepository settings;

    public EntryService(CustomerRepository customers, IntakeRepository intakes, DeliveryRepository deliveries,
                        PaymentRepository payments, SettingsRepository settings) {
        this.customers = customers;
        this.intakes = intakes;
        this.deliveries = deliveries;
        this.payments = payments;
        this.settings = settings;
    }

    /**
     * One transaction: either every filled card is saved, or none is.
     * If the payment insert failed after the intake was saved, the intake (and a new customer) is rolled back too.
     * Returns the customer id, so the caller can show the updated totals.
     */
    @Transactional
    public long save(EntryRequest req) {
        if (req.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "NOTHING_TO_SAVE",
                    "Fill at least one card: flour intake, rotis provided or payment");
        }
        long customerId = resolveCustomer(req);
        Settings current = settings.get();
        LocalDate date = req.date() != null ? req.date() : LocalDate.now();
        String notes = Text.clean(req.notes());

        if (req.flourKg() != null) {
            int expected = IntakeController.expectedRotis(req.flourKg(), current.rotisPerKg());
            intakes.insert(new Intake(0, customerId, null, date, req.flourKg(), expected, notes));
        }
        if (req.rotisCount() != null) {
            BigDecimal price = req.pricePerRoti() != null ? req.pricePerRoti() : current.pricePerRoti();
            BigDecimal amount = DeliveryController.amountFor(req.rotisCount(), price);
            deliveries.insert(new Delivery(0, customerId, null, date, req.rotisCount(), price, amount, notes));
        }
        if (req.paymentAmount() != null) {
            String mode = req.paymentMode() != null ? req.paymentMode() : "CASH";
            String kind = req.paymentKind() != null ? req.paymentKind() : "BALANCE";
            payments.insert(Payment.toSave(customerId, date, req.paymentAmount(), mode, kind, notes));
        }
        return customerId;
    }

    /** Existing customer by id, or create the new customer typed into the form. */
    private long resolveCustomer(EntryRequest req) {
        if (req.newCustomer() != null) {
            CustomerRequest c = req.newCustomer().clean();
            if (customers.phoneTaken(c.phone(), null)) {
                throw ApiException.conflict("PHONE_EXISTS",
                        "A customer with this phone number already exists. Choose them from Existing customer.");
            }
            return customers.insert(c);
        }
        if (req.customerId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CUSTOMER_REQUIRED", "Choose a customer or add a new one");
        }
        if (!customers.exists(req.customerId())) {
            throw ApiException.notFound("Customer");
        }
        return req.customerId();
    }
}
