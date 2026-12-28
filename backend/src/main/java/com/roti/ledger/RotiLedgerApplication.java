package com.roti.ledger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@SpringBootApplication
public class RotiLedgerApplication {

    public static void main(String[] args) {
        useDatabaseUrl(System.getenv("DATABASE_URL"));
        SpringApplication.run(RotiLedgerApplication.class, args);
    }

    /**
     * Neon and Render give the database as one link: postgresql://user:pass@host/db?sslmode=require.
     * Spring wants a jdbc: URL plus separate username and password, so split it here.
     * Also accepts what Neon's copy button sometimes gives: psql 'postgresql://...'.
     * If DATABASE_URL is not set, application.yml's DB_URL / DB_USERNAME / DB_PASSWORD are used.
     * Only the host is printed, never the password.
     */
    static void useDatabaseUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            System.out.println("[roti] DATABASE_URL is not set; using DB_URL or the local database");
            return;
        }
        String url = clean(raw);
        if (url.startsWith("jdbc:postgresql://")) {
            System.setProperty("spring.datasource.url", url);
            System.out.println("[roti] Using jdbc DATABASE_URL");
            return;
        }
        if (!(url.startsWith("postgres://") || url.startsWith("postgresql://"))) {
            throw new IllegalStateException(
                    "DATABASE_URL must start with postgresql:// (copy the connection string from Neon)");
        }
        URI uri = URI.create(url);
        String query = uri.getRawQuery() == null ? "sslmode=require" : uri.getRawQuery();
        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        System.setProperty("spring.datasource.url",
                "jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getPath() + "?" + query);
        String userInfo = uri.getRawUserInfo();
        if (userInfo != null) {
            String[] parts = userInfo.split(":", 2);
            System.setProperty("spring.datasource.username", decode(parts[0]));
            if (parts.length == 2) {
                System.setProperty("spring.datasource.password", decode(parts[1]));
            }
        }
        System.out.println("[roti] Using database host " + uri.getHost() + " from DATABASE_URL");
    }

    /** Removes a leading "psql", spaces and surrounding quotes. */
    static String clean(String raw) {
        String s = raw.trim();
        if (s.startsWith("psql")) {
            s = s.substring(4).trim();
        }
        while (!s.isEmpty() && (s.charAt(0) == '\'' || s.charAt(0) == '"')) {
            s = s.substring(1);
        }
        while (!s.isEmpty() && (s.endsWith("'") || s.endsWith("\""))) {
            s = s.substring(0, s.length() - 1);
        }
        return s.trim();
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }
}
