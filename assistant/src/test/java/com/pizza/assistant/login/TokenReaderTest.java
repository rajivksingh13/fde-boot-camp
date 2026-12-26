package com.pizza.assistant.login;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.KeyPair;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.Test;

class TokenReaderTest {

    private final TokenReader reader = TestLogin.readerAt(TestLogin.NOW);
    private final String asha = TestLogin.bearer("asha", "meera", "customer").substring("Bearer ".length());

    private void refused(String token, String reason) {
        assertEquals(reason, assertThrows(TokenReader.BadToken.class, () -> reader.read(token)).getMessage());
    }

    @Test
    void readsWhoIsAsking() {
        Person person = reader.read(asha);

        assertEquals("asha (customer, meera)", person.toString());
        assertFalse(person.isManager());
        assertFalse(person.toString().contains(asha)); // the token must never land in a log
    }

    @Test
    void refusesATokenThatSomebodyChanged() {
        String[] parts = asha.split("\\.");
        String manager = TestLogin.base64("""
                {"iss":"pizza-login","aud":"pizza-apps","sub":"asha","brand":"meera","role":"manager","exp":9999999999}""");

        refused(parts[0] + "." + manager + "." + parts[2], "wrong signature");
        assertThrows(TokenReader.BadToken.class, () -> reader.read(parts[0] + "." + manager + "."));
    }

    @Test
    void refusesATokenOfAnotherLogin() {
        KeyPair stranger = TestLogin.newKeys();

        refused(TestLogin.token("test-key", stranger, "pizza-apps", "asha", "meera", "manager"), "wrong signature");
        refused(TestLogin.token("other-key", stranger, "pizza-apps", "asha", "meera", "manager"), "unknown key");
    }

    @Test
    void refusesAnOldToken() {
        TokenReader later = TestLogin.readerAt(TestLogin.NOW.plusSeconds(900));

        assertEquals("expired", assertThrows(TokenReader.BadToken.class, () -> later.read(asha)).getMessage());
    }

    @Test
    void asksTheLoginForTheKeyOnlyOnce() {
        RSAPublicKey key = (RSAPublicKey) TestLogin.newKeys().getPublic();
        Base64.Encoder base64 = Base64.getUrlEncoder().withoutPadding();
        LoginClient login = mock(LoginClient.class);
        when(login.keys()).thenReturn(List.of(new LoginClient.Key("k1",
                base64.encodeToString(key.getModulus().toByteArray()), base64.encodeToString(key.getPublicExponent().toByteArray()))));
        LoginKeys keys = new LoginKeys(login);

        for (int i = 0; i < 100; i++) {
            assertEquals(key, keys.find("k1"));
            keys.find("invented-" + i); // an attacker can't use us to flood the login
        }
        verify(login, times(1)).keys();
    }
}
