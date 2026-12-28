package com.roti.ledger.intake;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class IntakeRepository {

    private static final String SELECT = """
            SELECT i.id, i.customer_id, c.name, i.entry_date, i.flour_kg, i.rotis_expected, i.notes
            FROM intakes i JOIN customers c ON c.id = i.customer_id
            """;
    private static final String ORDER = " ORDER BY i.entry_date DESC, i.id DESC";

    private static final RowMapper<Intake> MAPPER = (rs, n) -> new Intake(
            rs.getLong("id"),
            rs.getLong("customer_id"),
            rs.getString("name"),
            rs.getDate("entry_date").toLocalDate(),
            rs.getBigDecimal("flour_kg"),
            rs.getInt("rotis_expected"),
            rs.getString("notes"));

    private final JdbcClient jdbc;

    public IntakeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** All intakes, or one customer's when customerId is given. Uses intakes_customer_idx. */
    public List<Intake> find(Long customerId) {
        if (customerId == null) {
            return jdbc.sql(SELECT + ORDER).query(MAPPER).list();
        }
        return jdbc.sql(SELECT + " WHERE i.customer_id = :id" + ORDER).param("id", customerId).query(MAPPER).list();
    }

    public Optional<Intake> findById(long id) {
        return jdbc.sql(SELECT + " WHERE i.id = :id").param("id", id).query(MAPPER).optional();
    }

    public long insert(Intake i) {
        return jdbc.sql("""
                        INSERT INTO intakes (customer_id, entry_date, flour_kg, rotis_expected, notes)
                        VALUES (:customerId, :entryDate, :flourKg, :expected, :notes) RETURNING id""")
                .param("customerId", i.customerId())
                .param("entryDate", i.entryDate())
                .param("flourKg", i.flourKg())
                .param("expected", i.rotisExpected())
                .param("notes", i.notes())
                .query(Long.class).single();
    }

    public int delete(long id) {
        return jdbc.sql("DELETE FROM intakes WHERE id = :id").param("id", id).update();
    }
}
