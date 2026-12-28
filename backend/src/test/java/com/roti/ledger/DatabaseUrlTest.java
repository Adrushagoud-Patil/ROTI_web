package com.roti.ledger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** A Neon-style link becomes the jdbc URL, username and password Spring needs. */
class DatabaseUrlTest {

    @AfterEach
    void clear() {
        System.clearProperty("spring.datasource.url");
        System.clearProperty("spring.datasource.username");
        System.clearProperty("spring.datasource.password");
    }

    @Test
    void neonLinkIsSplit() {
        RotiLedgerApplication.useDatabaseUrl(
                "postgresql://roti_owner:p%40ss@ep-cool-1.ap-southeast-1.aws.neon.tech/roti?sslmode=require");
        assertEquals("jdbc:postgresql://ep-cool-1.ap-southeast-1.aws.neon.tech:5432/roti?sslmode=require",
                System.getProperty("spring.datasource.url"));
        assertEquals("roti_owner", System.getProperty("spring.datasource.username"));
        assertEquals("p@ss", System.getProperty("spring.datasource.password"));
    }

    @Test
    void missingSslModeDefaultsToRequire() {
        RotiLedgerApplication.useDatabaseUrl("postgres://u:p@host:6543/db");
        assertEquals("jdbc:postgresql://host:6543/db?sslmode=require", System.getProperty("spring.datasource.url"));
    }

    @Test
    void neonPsqlSnippetWithQuotesIsAccepted() {
        RotiLedgerApplication.useDatabaseUrl(
                "psql 'postgresql://u:p@ep-x.ap-southeast-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require'");
        assertEquals("jdbc:postgresql://ep-x.ap-southeast-1.aws.neon.tech:5432/neondb?sslmode=require&channel_binding=require",
                System.getProperty("spring.datasource.url"));
        assertEquals("u", System.getProperty("spring.datasource.username"));
    }

    @Test
    void wrongValueStopsWithAClearMessage() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> RotiLedgerApplication.useDatabaseUrl("my-database-password"));
    }

    @Test
    void noLinkChangesNothing() {
        RotiLedgerApplication.useDatabaseUrl(null);
        assertNull(System.getProperty("spring.datasource.url"));
    }
}
