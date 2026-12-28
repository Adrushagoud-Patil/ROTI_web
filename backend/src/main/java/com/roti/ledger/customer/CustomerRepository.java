package com.roti.ledger.customer;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class CustomerRepository {

    /*
     * Totals are summed per customer in three small GROUP BY subqueries and then joined.
     * Joining intakes, deliveries and payments directly would multiply rows (3 x 2 x 2 = 12)
     * and double-count the money. Cost: one pass over each table, O(I + D + P).
     */
    private static final String SUMMARY_SQL = """
            SELECT c.id, c.name, c.phone, c.address, c.notes, c.created_at,
                   COALESCE(i.kg, 0)       AS flour_kg,
                   COALESCE(i.expected, 0) AS rotis_expected,
                   COALESCE(d.rotis, 0)    AS rotis_provided,
                   COALESCE(i.expected, 0) - COALESCE(d.rotis, 0) AS rotis_remaining,
                   COALESCE(d.amount, 0)   AS total_amount,
                   COALESCE(p.advance, 0)  AS advance_paid,
                   COALESCE(p.paid, 0) - COALESCE(p.advance, 0) AS balance_paid,
                   COALESCE(p.paid, 0)     AS total_paid,
                   COALESCE(d.amount, 0) - COALESCE(p.paid, 0) AS pending
            FROM customers c
            LEFT JOIN (SELECT customer_id, SUM(flour_kg) kg, SUM(rotis_expected) expected
                       FROM intakes GROUP BY customer_id) i ON i.customer_id = c.id
            LEFT JOIN (SELECT customer_id, SUM(rotis_count) rotis, SUM(amount) amount
                       FROM deliveries GROUP BY customer_id) d ON d.customer_id = c.id
            LEFT JOIN (SELECT customer_id, SUM(amount) paid,
                              SUM(amount) FILTER (WHERE kind = 'ADVANCE') advance
                       FROM payments GROUP BY customer_id) p ON p.customer_id = c.id
            """;

    private static final RowMapper<CustomerSummary> MAPPER = (rs, n) -> new CustomerSummary(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("phone"),
            rs.getString("address"),
            rs.getString("notes"),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getBigDecimal("flour_kg"),
            rs.getLong("rotis_expected"),
            rs.getLong("rotis_provided"),
            rs.getLong("rotis_remaining"),
            rs.getBigDecimal("total_amount"),
            rs.getBigDecimal("advance_paid"),
            rs.getBigDecimal("balance_paid"),
            rs.getBigDecimal("total_paid"),
            rs.getBigDecimal("pending"));

    private final JdbcClient jdbc;

    public CustomerRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** All customers, optionally filtered by name or phone. The search text is a bound parameter, never glued into SQL. */
    public List<CustomerSummary> findAll(String search) {
        if (search == null || search.isBlank()) {
            return jdbc.sql(SUMMARY_SQL + " ORDER BY c.name").query(MAPPER).list();
        }
        String like = "%" + escapeLike(search.trim()) + "%";
        return jdbc.sql(SUMMARY_SQL + " WHERE c.name ILIKE :q OR c.phone LIKE :q ORDER BY c.name")
                .param("q", like)
                .query(MAPPER)
                .list();
    }

    public Optional<CustomerSummary> findById(long id) {
        return jdbc.sql(SUMMARY_SQL + " WHERE c.id = :id").param("id", id).query(MAPPER).optional();
    }

    public boolean exists(long id) {
        return jdbc.sql("SELECT 1 FROM customers WHERE id = :id").param("id", id).query(Integer.class).optional().isPresent();
    }

    public boolean phoneTaken(String phone, Long exceptId) {
        return jdbc.sql("SELECT 1 FROM customers WHERE phone = :phone AND id <> COALESCE(:exceptId, -1)")
                .param("phone", phone)
                .param("exceptId", exceptId)
                .query(Integer.class).optional().isPresent();
    }

    public long insert(CustomerRequest c) {
        return jdbc.sql("""
                        INSERT INTO customers (name, phone, address, notes)
                        VALUES (:name, :phone, :address, :notes) RETURNING id""")
                .param("name", c.name())
                .param("phone", c.phone())
                .param("address", c.address())
                .param("notes", c.notes())
                .query(Long.class).single();
    }

    public int update(long id, CustomerRequest c) {
        return jdbc.sql("""
                        UPDATE customers SET name = :name, phone = :phone, address = :address, notes = :notes
                        WHERE id = :id""")
                .param("id", id)
                .param("name", c.name())
                .param("phone", c.phone())
                .param("address", c.address())
                .param("notes", c.notes())
                .update();
    }

    public boolean hasHistory(long id) {
        return jdbc.sql("""
                        SELECT EXISTS (SELECT 1 FROM intakes WHERE customer_id = :id)
                            OR EXISTS (SELECT 1 FROM deliveries WHERE customer_id = :id)
                            OR EXISTS (SELECT 1 FROM payments WHERE customer_id = :id)""")
                .param("id", id)
                .query(Boolean.class).single();
    }

    public int delete(long id) {
        return jdbc.sql("DELETE FROM customers WHERE id = :id").param("id", id).update();
    }

    /** Escape % and _ so a search for "50%" matches the text, not everything. */
    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
