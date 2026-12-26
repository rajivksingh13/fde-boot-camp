package com.pizza.assistant.login;

import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * Remembers the public keys of the login. We ask for them once, and again only if a token names a key that we don't
 * know. So a question doesn't need a call to the login, and people who are signed in can go on if the login is down.
 */
@Component
public class LoginKeys {

    private static final long PAUSE_NANOS = 5_000_000_000L;

    private final LoginClient login;
    private Map<String, PublicKey> keys = Map.of();
    private long nextTry = System.nanoTime();

    public LoginKeys(LoginClient login) {
        this.login = login;
    }

    /** @return null if the login has no such key */
    public synchronized PublicKey find(String id) {
        // The pause protects the login from somebody who sends thousands of tokens with invented keys.
        if (!keys.containsKey(id) && System.nanoTime() - nextTry >= 0) {
            keys = load();
            nextTry = System.nanoTime() + PAUSE_NANOS;
        }
        return keys.get(id);
    }

    private Map<String, PublicKey> load() {
        Map<String, PublicKey> loaded = new HashMap<>();
        for (LoginClient.Key key : login.keys()) {
            try {
                loaded.put(key.kid(), KeyFactory.getInstance("RSA")
                        .generatePublic(new RSAPublicKeySpec(number(key.n()), number(key.e()))));
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException("The login has sent a key that we can't use", e);
            }
        }
        return loaded;
    }

    private static BigInteger number(String base64) {
        return new BigInteger(1, Base64.getUrlDecoder().decode(base64));
    }
}
