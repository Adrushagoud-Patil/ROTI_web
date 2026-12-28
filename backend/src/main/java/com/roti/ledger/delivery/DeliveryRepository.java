package com.roti.ledger.delivery;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class DeliveryRepository {

    private static final String SELECT = """
            SELECT d.id, d.customer_id, c.name, d.delivered_on, d.rotis_count, d.price_per_roti, d.amount, d.notes
            FROM deliveries d JOIN customers c ON c.id = d.customer_id
            """;
    private static final String ORDER = " ORDER BY d.delivered_on DESC, d.id DESC";

    private static final RowMapper<Delivery> MAPPER = (rs, n) -> new Delivery(
            rs.getLong("id"),
            rs.getLong("customer_id"),
            rs.getString("name"),
            rs.getDate("delivered_on").toLocalDate(),
            rs.getInt("rotis_count"),
            rs.getBigDecimal("price_per_roti"),
            rs.getBigDecimal("amount"),
            rs.getString("notes"));

    private final JdbcClient jdbc;

    public DeliveryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Delivery> find(Long customerId) {
        if (customerId == null) {
            return jdbc.sql(SELECT + ORDER).query(MAPPER).list();
        }
        return jdbc.sql(SELECT + " WHERE d.customer_id = :id" + ORDER).param("id", customerId).query(MAPPER).list();
    }

    public Optional<Delivery> findById(long id) {
        return jdbc.sql(SELECT + " WHERE d.id = :id").param("id", id).query(MAPPER).optional();
    }

    public long insert(Delivery d) {
        return jdbc.sql("""
                        INSERT INTO deliveries (customer_id, delivered_on, rotis_count, price_per_roti, amount, notes)
                        VALUES (:customerId, :date, :rotis, :price, :amount, :notes) RETURNING id""")
                .param("customerId", d.customerId())
                .param("date", d.deliveredOn())
                .param("rotis", d.rotisCount())
                .param("price", d.pricePerRoti())
                .param("amount", d.amount())
                .param("notes", d.notes())
                .query(Long.class).single();
    }

    public int delete(long id) {
        return jdbc.sql("DELETE FROM deliveries WHERE id = :id").param("id", id).update();
    }
}
