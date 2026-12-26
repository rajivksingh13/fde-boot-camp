package com.pizza.assistant.login;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import tools.jackson.databind.json.JsonMapper;

/** Plays the login: writes real tokens with a key that exists only during the tests. */
public final class TestLogin {

    static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    private static final KeyPair KEYS = newKeys();

    private TestLogin() {
    }

    static KeyPair newKeys() {
        try {
            return KeyPairGenerator.getInstance("RSA").generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    static TokenReader readerAt(Instant time) {
        return new TokenReader(id -> id.equals("test-key") ? KEYS.getPublic() : null,
                Clock.fixed(time, ZoneOffset.UTC), JsonMapper.builder().build());
    }

    public static TokenFilter filter() {
        return new TokenFilter(readerAt(NOW));
    }

    /** The complete value of the header "Authorization". Valid for 15 minutes. */
    public static String bearer(String person, String brand, String role) {
        return "Bearer " + token("test-key", KEYS, "pizza-apps", person, brand, role);
    }

    static String token(String keyId, KeyPair keys, String audience, String person, String brand, String role) {
        String text = base64("{\"alg\":\"RS256\",\"kid\":\"" + keyId + "\"}") + "." + base64("""
                {"iss":"pizza-login","aud":"%s","sub":"%s","brand":"%s","role":"%s","exp":%d}"""
                .formatted(audience, person, brand, role, NOW.getEpochSecond() + 900));
        try {
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(keys.getPrivate());
            signature.update(text.getBytes(StandardCharsets.US_ASCII));
            return text + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(signature.sign());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    static String base64(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }
}
