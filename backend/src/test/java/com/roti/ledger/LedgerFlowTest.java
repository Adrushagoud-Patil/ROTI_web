package com.roti.ledger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Real HTTP calls against the app and the local roti_test Postgres database. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:postgresql://localhost:5432/roti_test")
class LedgerFlowTest {

    @LocalServerPort
    int port;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    ObjectMapper json;

    private final HttpClient http = HttpClient.newHttpClient();

    record Res(int status, JsonNode body, byte[] raw) {
    }

    @BeforeEach
    void clean() {
        jdbc.sql("TRUNCATE intakes, deliveries, payments, customers RESTART IDENTITY").update();
        jdbc.sql("UPDATE settings SET price_per_roti = 3.00, rotis_per_kg = 20").update();
    }

    @Test
    void flourIntakeOwesRotisAndOnlyProvidedRotisAreCharged() throws Exception {
        long id = createCustomer("Ravi", "9876543210");

        // 2.5 kg x 20 = 50 rotis owed, nothing charged yet
        Res intake = call("POST", "/api/intakes", "{\"customer_id\": " + id + ", \"flour_kg\": 2.5}");
        assertEquals(201, intake.status());
        assertEquals(50, intake.body().get("rotis_expected").asInt());

        // 30 rotis given at Rs 3 = Rs 90
        Res first = call("POST", "/api/deliveries", "{\"customer_id\": " + id + ", \"rotis_count\": 30}");
        assertEquals(201, first.status());
        assertEquals(90.00, first.body().get("amount").asDouble(), 0.001);

        // Owner raises the price to Rs 4. Old delivery must stay Rs 90.
        assertEquals(200, call("PUT", "/api/settings", "{\"price_per_roti\": 4, \"rotis_per_kg\": 20}").status());
        Res second = call("POST", "/api/deliveries", "{\"customer_id\": " + id + ", \"rotis_count\": 20}");
        assertEquals(80.00, second.body().get("amount").asDouble(), 0.001);

        call("POST", "/api/payments", "{\"customer_id\": " + id + ", \"amount\": 100, \"mode\": \"UPI\"}");
        call("POST", "/api/payments", "{\"customer_id\": " + id + ", \"amount\": 50}");

        // Newest payment first: bill 170, paid 100 + 50 = 150, remaining 20
        JsonNode latest = call("GET", "/api/payments?customer_id=" + id, null).body().get(0);
        assertEquals(170.00, latest.get("bill_to_date").asDouble(), 0.001);
        assertEquals(150.00, latest.get("paid_to_date").asDouble(), 0.001);
        assertEquals(20.00, latest.get("remaining").asDouble(), 0.001);

        JsonNode c = call("GET", "/api/customers/" + id, null).body();
        assertEquals(50, c.get("rotis_expected").asInt());
        assertEquals(50, c.get("rotis_provided").asInt());
        assertEquals(0, c.get("rotis_remaining").asInt());
        assertEquals(170.00, c.get("total_amount").asDouble(), 0.001);
        assertEquals(150.00, c.get("total_paid").asDouble(), 0.001);
        assertEquals(20.00, c.get("pending").asDouble(), 0.001);

        JsonNode totals = call("GET", "/api/dashboard", null).body().get("totals");
        assertEquals(50, totals.get("rotis_provided").asInt());
        assertEquals(20.0, totals.get("total_pending").asDouble(), 0.001);
    }

    @Test
    void manualPriceOnADeliveryOverridesTheSetPrice() throws Exception {
        long id = createCustomer("Sita", "9000000001");
        Res r = call("POST", "/api/deliveries",
                "{\"customer_id\": " + id + ", \"rotis_count\": 18, \"price_per_roti\": 2.5}");
        assertEquals(45.00, r.body().get("amount").asDouble(), 0.001);
    }

    @Test
    void badInputGives400AndDuplicatePhoneGives409() throws Exception {
        Res bad = call("POST", "/api/customers", "{\"name\": \"\", \"phone\": \"12\"}");
        assertEquals(400, bad.status());
        assertEquals("VALIDATION_FAILED", bad.body().path("error").path("code").asString());

        createCustomer("Ravi", "9876543210");
        assertEquals(409, call("POST", "/api/customers", "{\"name\": \"Other\", \"phone\": \"9876543210\"}").status());

        assertEquals(404, call("POST", "/api/intakes", "{\"customer_id\": 999, \"flour_kg\": 1}").status());
        assertEquals(400, call("POST", "/api/deliveries", "{\"customer_id\": 1, \"rotis_count\": 0}").status());
    }

    @Test
    void customerWithHistoryCannotBeDeleted() throws Exception {
        long id = createCustomer("Ravi", "9876543210");
        call("POST", "/api/payments", "{\"customer_id\": " + id + ", \"amount\": 10}");
        assertEquals(409, call("DELETE", "/api/customers/" + id, null).status());
    }

    @Test
    void excelExportReturnsAnXlsxFile() throws Exception {
        long id = createCustomer("=HYPERLINK(\"x\")", "9876543210");
        call("POST", "/api/intakes", "{\"customer_id\": " + id + ", \"flour_kg\": 1}");
        call("POST", "/api/deliveries", "{\"customer_id\": " + id + ", \"rotis_count\": 20}");
        Res x = call("GET", "/api/export/excel", null);
        assertEquals(200, x.status());
        // .xlsx is a zip file: it starts with the bytes "PK"
        assertTrue(x.raw().length > 100 && x.raw()[0] == 'P' && x.raw()[1] == 'K');
    }

    @Test
    void oneEntryFormSavesFlourRotisAndPaymentTogether() throws Exception {
        long id = createCustomer("Meena", "9000000002");
        Res r = call("POST", "/api/entries", "{\"customer_id\": " + id
                + ", \"flour_kg\": 2, \"rotis_count\": 40, \"price_per_roti\": 3, \"payment_amount\": 100}");
        assertEquals(201, r.status());
        assertEquals(40, r.body().get("rotis_expected").asInt());
        assertEquals(120.00, r.body().get("total_amount").asDouble(), 0.001);
        assertEquals(20.00, r.body().get("pending").asDouble(), 0.001);

        // Empty form is refused
        assertEquals(400, call("POST", "/api/entries", "{\"customer_id\": " + id + "}").status());
    }

    @Test
    void invalidEntryFormSavesNothing() throws Exception {
        long id = createCustomer("Meena", "9000000002");
        // Payment mode is invalid: the whole form is rejected, the flour part is not saved
        Res r = call("POST", "/api/entries", "{\"customer_id\": " + id
                + ", \"flour_kg\": 2, \"payment_amount\": 50, \"payment_mode\": \"CHEQUE\"}");
        assertEquals(400, r.status());
        assertEquals(0, jdbc.sql("SELECT COUNT(*) FROM intakes").query(Integer.class).single());
    }

    @Test
    void advancePlusLaterPaymentEqualsTotalPaid() throws Exception {
        long id = createCustomer("Asha", "9000000003");
        // Rs 100 advance before any rotis: shows as advance (pending -100)
        call("POST", "/api/payments", "{\"customer_id\": " + id + ", \"amount\": 100, \"kind\": \"ADVANCE\"}");
        assertEquals(-100.00, call("GET", "/api/customers/" + id, null).body().get("pending").asDouble(), 0.001);

        // 50 rotis x Rs 3 = Rs 150, then Rs 50 remaining paid later
        call("POST", "/api/deliveries", "{\"customer_id\": " + id + ", \"rotis_count\": 50}");
        call("POST", "/api/payments", "{\"customer_id\": " + id + ", \"amount\": 50, \"kind\": \"BALANCE\"}");

        JsonNode c = call("GET", "/api/customers/" + id, null).body();
        assertEquals(150.00, c.get("total_amount").asDouble(), 0.001);
        assertEquals(100.00, c.get("advance_paid").asDouble(), 0.001);
        assertEquals(50.00, c.get("balance_paid").asDouble(), 0.001);
        assertEquals(150.00, c.get("total_paid").asDouble(), 0.001);
        assertEquals(0.00, c.get("pending").asDouble(), 0.001);

        assertEquals(400, call("POST", "/api/payments",
                "{\"customer_id\": " + id + ", \"amount\": 5, \"kind\": \"LOAN\"}").status());
    }

    @Test
    void entryFormCanCreateANewCustomer() throws Exception {
        Res r = call("POST", "/api/entries", "{\"new_customer\": {\"name\": \"Ravi\", \"phone\": \"9111111111\"},"
                + " \"flour_kg\": 1, \"payment_amount\": 30, \"payment_kind\": \"ADVANCE\"}");
        assertEquals(201, r.status());
        assertEquals("Ravi", r.body().get("name").asString());
        assertEquals(20, r.body().get("rotis_expected").asInt());
        assertEquals(30.00, r.body().get("advance_paid").asDouble(), 0.001);

        // Same phone again: 409, and nothing from this second form is saved
        Res dup = call("POST", "/api/entries", "{\"new_customer\": {\"name\": \"X\", \"phone\": \"9111111111\"},"
                + " \"flour_kg\": 5}");
        assertEquals(409, dup.status());
        assertEquals(1, jdbc.sql("SELECT COUNT(*) FROM intakes").query(Integer.class).single());

        // Neither existing nor new customer: 400
        assertEquals(400, call("POST", "/api/entries", "{\"flour_kg\": 1}").status());
    }

    private long createCustomer(String name, String phone) throws Exception {
        Res r = call("POST", "/api/customers", json.writeValueAsString(Map.of("name", name, "phone", phone)));
        assertEquals(201, r.status());
        return r.body().get("id").asLong();
    }

    private Res call(String method, String path, String body) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        HttpResponse<byte[]> res = http.send(b.build(), HttpResponse.BodyHandlers.ofByteArray());
        String type = res.headers().firstValue("Content-Type").orElse("");
        JsonNode node = type.contains("json") && res.body().length > 0 ? json.readTree(res.body()) : null;
        return new Res(res.statusCode(), node, res.body());
    }
}
