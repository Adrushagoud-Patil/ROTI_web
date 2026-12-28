package com.roti.ledger;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** With APP_PASSWORD set, every page and API needs the password, except /health. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/roti_test",
        "APP_PASSWORD=test-pass-123"})
class PasswordTest {

    @LocalServerPort
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void passwordIsRequiredWhenSet() throws Exception {
        assertEquals(401, get("/api/dashboard", null));
        assertEquals(401, get("/", null));
        assertEquals(401, get("/api/dashboard", "owner:wrong"));
        assertEquals(200, get("/api/dashboard", "owner:test-pass-123"));
        assertEquals(200, get("/health", null));
    }

    private int get(String path, String userPass) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (userPass != null) {
            b.header("Authorization", "Basic " + Base64.getEncoder().encodeToString(userPass.getBytes(StandardCharsets.UTF_8)));
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
