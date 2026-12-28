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
     * If DATABASE_URL is not set, application.yml's DB_URL / DB_USERNAME / DB_PASSWORD are used.
     */
    static void useDatabaseUrl(String url) {
        if (url == null || !(url.startsWith("postgres://") || url.startsWith("postgresql://"))) {
            return;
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
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }
}
