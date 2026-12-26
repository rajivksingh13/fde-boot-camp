package com.pizza.order.login;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Map;

import org.junit.jupiter.api.Test;

class TokensTest {

    private final Tokens tokens = TestTokens.at(TestTokens.NOW);
    private final Person asha = new Person("asha", "meera", "customer");

    private void refused(String token, String reason) {
        assertEquals(reason, assertThrows(Tokens.BadToken.class, () -> tokens.read(token)).getMessage());
    }

    private static String base64(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void readsWhatItHasWritten() {
        assertEquals(asha, tokens.read(tokens.write(asha)));
    }

    @Test
    void aCustomerCantMakeHimselfAManager() {
        String[] parts = tokens.write(asha).split("\\.");
        String content = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String changed = base64(content.replace("customer", "manager"));

        assertTrue(content.contains("customer"));
        refused(parts[0] + "." + changed + "." + parts[2], "wrong signature");
    }

    @Test
    void aTokenWithoutASignatureIsRefused() {
        String[] parts = tokens.write(asha).split("\\.");

        assertThrows(Tokens.BadToken.class, () -> tokens.read(base64("{\"alg\":\"none\"}") + "." + parts[1] + "."));
    }

    @Test
    void aTokenOfAnotherLoginIsRefused() {
        Tokens stranger = new Tokens("test-key", TestTokens.newKeys(), Duration.ofMinutes(15),
                Clock.fixed(TestTokens.NOW, ZoneOffset.UTC), TestTokens.JSON);

        refused(stranger.write(asha), "wrong signature");
    }

    @Test
    void anOldTokenIsRefused() {
        String token = tokens.write(asha);

        assertEquals(asha, TestTokens.at(TestTokens.NOW.plusSeconds(899)).read(token));
        assertThrows(Tokens.BadToken.class, () -> TestTokens.at(TestTokens.NOW.plusSeconds(900)).read(token));
    }

    @Test
    void nonsenseIsRefused() {
        for (String text : new String[] {"", "abc", "a.b.c", "...", "ä.ö.ü"}) {
            assertThrows(Tokens.BadToken.class, () -> tokens.read(text), text);
        }
    }

    @Test
    void thePublicKeyContainsNothingSecret() {
        String keys = tokens.publicKeys().toString();

        assertTrue(keys.contains("test-key"));
        assertFalse(keys.matches(".*\\b(d|p|q)=.*")); // these letters are the private part of an RSA key
    }

    @Test
    void theLoginNeedsTheRightPassword() {
        People people = new People(Map.of("asha", new People.Entry("meera", "customer")), "pizza", 15);

        assertEquals(asha, people.check("asha", "pizza").orElseThrow());
        assertTrue(people.check("asha", "wrong").isEmpty());
        assertTrue(people.check("asha", null).isEmpty());
        assertTrue(people.check("nobody", "pizza").isEmpty());
        assertTrue(people.check(null, "pizza").isEmpty());
    }
}
