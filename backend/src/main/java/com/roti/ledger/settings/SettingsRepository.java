package com.roti.ledger.settings;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class SettingsRepository {

    private final JdbcClient jdbc;

    public SettingsRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Settings get() {
        return jdbc.sql("SELECT price_per_roti, rotis_per_kg FROM settings WHERE id = 1")
                .query((rs, n) -> new Settings(rs.getBigDecimal(1), rs.getInt(2)))
                .single();
    }

    public Settings update(Settings s) {
        jdbc.sql("UPDATE settings SET price_per_roti = :price, rotis_per_kg = :perKg, updated_at = now() WHERE id = 1")
                .param("price", s.pricePerRoti())
                .param("perKg", s.rotisPerKg())
                .update();
        return get();
    }
}
