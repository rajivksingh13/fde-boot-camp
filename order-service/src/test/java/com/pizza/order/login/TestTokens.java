package com.pizza.order.login;

import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import tools.jackson.databind.json.JsonMapper;

/** Real tokens with a key that exists only during the tests. */
public final class TestTokens {

    static final KeyPair KEYS = newKeys();
    static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    static final JsonMapper JSON = JsonMapper.builder().build();

    private TestTokens() {
    }

    static KeyPair newKeys() {
        try {
            return LoginConfig.newKeys();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    static Tokens at(Instant time) {
        return new Tokens("test-key", KEYS, Duration.ofMinutes(15), Clock.fixed(time, ZoneOffset.UTC), JSON);
    }

    public static TokenFilter filter() {
        return new TokenFilter(at(NOW));
    }

    /** The complete value of the header "Authorization". */
    public static String bearer(String person, String brand, String role) {
        return "Bearer " + at(NOW).write(new Person(person, brand, role));
    }
}
