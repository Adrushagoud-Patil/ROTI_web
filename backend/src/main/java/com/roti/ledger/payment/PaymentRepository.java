package com.roti.ledger.payment;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class PaymentRepository {

    /*
     * Running balance per payment.
     * paid_to_date: a window SUM over the customer's payments in date order (one sort, O(P log P)).
     * bill_to_date: deliveries of that customer up to the payment date (uses deliveries_customer_idx).
     * The inner query computes over ALL payments first; the outer WHERE filters after, so filtering
     * by customer or id never changes the running numbers.
     */
    private static final String SELECT = """
            SELECT * FROM (
              SELECT p.id, p.customer_id, c.name, p.paid_on, p.amount, p.mode, p.kind, p.notes,
                     SUM(p.amount) OVER (PARTITION BY p.customer_id ORDER BY p.paid_on, p.id) AS paid_to_date,
                     (SELECT COALESCE(SUM(d.amount), 0) FROM deliveries d
                       WHERE d.customer_id = p.customer_id AND d.delivered_on <= p.paid_on) AS bill_to_date
              FROM payments p JOIN customers c ON c.id = p.customer_id
            ) p
            """;
    private static final String ORDER = " ORDER BY p.paid_on DESC, p.id DESC";

    private static final RowMapper<Payment> MAPPER = (rs, n) -> new Payment(
            rs.getLong("id"),
            rs.getLong("customer_id"),
            rs.getString("name"),
            rs.getDate("paid_on").toLocalDate(),
            rs.getBigDecimal("amount"),
            rs.getString("mode"),
            rs.getString("kind"),
            rs.getString("notes"),
            rs.getBigDecimal("bill_to_date"),
            rs.getBigDecimal("paid_to_date"),
            rs.getBigDecimal("bill_to_date").subtract(rs.getBigDecimal("paid_to_date")));

    private final JdbcClient jdbc;

    public PaymentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Payment> find(Long customerId) {
        if (customerId == null) {
            return jdbc.sql(SELECT + ORDER).query(MAPPER).list();
        }
        return jdbc.sql(SELECT + " WHERE p.customer_id = :id" + ORDER).param("id", customerId).query(MAPPER).list();
    }

    public Optional<Payment> findById(long id) {
        return jdbc.sql(SELECT + " WHERE p.id = :id").param("id", id).query(MAPPER).optional();
    }

    public long insert(Payment p) {
        return jdbc.sql("""
                        INSERT INTO payments (customer_id, paid_on, amount, mode, kind, notes)
                        VALUES (:customerId, :paidOn, :amount, :mode, :kind, :notes) RETURNING id""")
                .param("customerId", p.customerId())
                .param("paidOn", p.paidOn())
                .param("amount", p.amount())
                .param("mode", p.mode())
                .param("kind", p.kind())
                .param("notes", p.notes())
                .query(Long.class).single();
    }

    public int delete(long id) {
        return jdbc.sql("DELETE FROM payments WHERE id = :id").param("id", id).update();
    }
}
