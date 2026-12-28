package com.roti.ledger.dashboard;

import com.roti.ledger.settings.SettingsRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class DashboardController {

    /*
     * All card numbers in one round trip. Each subquery is one aggregate scan of its table.
     * Pending is worked out per customer and only positive balances are added, so one customer's
     * advance never hides another customer's dues.
     */
    private static final String TOTALS_SQL = """
            SELECT
              (SELECT COUNT(*) FROM customers)                              AS customers,
              (SELECT COALESCE(SUM(flour_kg), 0) FROM intakes)              AS flour_kg_taken,
              (SELECT COALESCE(SUM(rotis_expected), 0) FROM intakes)        AS rotis_expected,
              (SELECT COALESCE(SUM(rotis_count), 0) FROM deliveries)        AS rotis_provided,
              (SELECT COALESCE(SUM(amount), 0) FROM deliveries)             AS total_amount,
              (SELECT COALESCE(SUM(amount), 0) FROM payments)               AS total_paid,
              (SELECT COALESCE(SUM(amount), 0) FROM payments WHERE kind = 'ADVANCE') AS advance_paid,
              (SELECT COALESCE(SUM(GREATEST(bal, 0)), 0) FROM (
                  SELECT COALESCE(d.amt, 0) - COALESCE(p.amt, 0) AS bal
                  FROM customers c
                  LEFT JOIN (SELECT customer_id, SUM(amount) amt FROM deliveries GROUP BY customer_id) d ON d.customer_id = c.id
                  LEFT JOIN (SELECT customer_id, SUM(amount) amt FROM payments GROUP BY customer_id) p ON p.customer_id = c.id
              ) b)                                                           AS total_pending,
              (SELECT COALESCE(SUM(flour_kg), 0) FROM intakes WHERE entry_date = CURRENT_DATE)         AS today_flour_kg,
              (SELECT COALESCE(SUM(rotis_count), 0) FROM deliveries WHERE delivered_on = CURRENT_DATE) AS today_rotis,
              (SELECT COALESCE(SUM(amount), 0) FROM payments WHERE paid_on = CURRENT_DATE)             AS today_paid
            """;

    private final JdbcClient jdbc;
    private final SettingsRepository settings;

    public DashboardController(JdbcClient jdbc, SettingsRepository settings) {
        this.jdbc = jdbc;
        this.settings = settings;
    }

    @GetMapping("/api/dashboard")
    public Map<String, Object> dashboard() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totals", jdbc.sql(TOTALS_SQL).query().singleRow());
        out.put("settings", settings.get());
        return out;
    }
}
