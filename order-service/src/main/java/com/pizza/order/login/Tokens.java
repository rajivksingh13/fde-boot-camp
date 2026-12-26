package com.pizza.order.login;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes and checks signed tokens (JWT). A token has three parts: header.content.signature. Everybody can read the
 * content, but only the owner of the private key can write a valid signature. So nobody can change "customer"
 * into "manager".
 *
 * <p>In plain Java, to show that there is no magic. In a real project, use Spring Security for this.
 */
public class Tokens {

    public static final String ISSUER = "pizza-login";
    public static final String AUDIENCE = "pizza-apps";

    private static final Base64.Encoder ENCODE = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODE = Base64.getUrlDecoder();

    private final String keyId;
    private final KeyPair keys;
    private final Duration valid;
    private final Clock clock;
    private final JsonMapper json;

    public Tokens(String keyId, KeyPair keys, Duration valid, Clock clock, JsonMapper json) {
        this.keyId = keyId;
        this.keys = keys;
        this.valid = valid;
        this.clock = clock;
        this.json = json;
    }

    public String write(Person person) {
        long now = clock.instant().getEpochSecond();
        Map<String, Object> content = new TreeMap<>(Map.of(
                "iss", ISSUER, "aud", AUDIENCE, "sub", person.id(), "brand", person.brand(), "role", person.role(),
                "iat", now, "exp", now + valid.toSeconds()));
        String text = part(Map.of("alg", "RS256", "typ", "JWT", "kid", keyId)) + "." + part(content);
        try {
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(keys.getPrivate());
            signature.update(text.getBytes(StandardCharsets.US_ASCII));
            return text + "." + ENCODE.encodeToString(signature.sign());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Can't sign a token", e);
        }
    }

    /** @throws BadToken if we did not write this token, if somebody changed it, or if it is too old */
    public Person read(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3) {
                throw new BadToken("not a token");
            }
            // We decide the algorithm, not the token. Otherwise an attacker could write "alg": "none".
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initVerify(keys.getPublic());
            signature.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            if (!signature.verify(DECODE.decode(parts[2]))) {
                throw new BadToken("wrong signature");
            }
            JsonNode content = json.readTree(DECODE.decode(parts[1]));
            if (!ISSUER.equals(content.path("iss").asString()) || !AUDIENCE.equals(content.path("aud").asString())) {
                throw new BadToken("made for somebody else");
            }
            if (content.path("exp").asLong() <= clock.instant().getEpochSecond()) {
                throw new BadToken("expired");
            }
            return new Person(content.path("sub").asString(), content.path("brand").asString(),
                    content.path("role").asString());
        } catch (GeneralSecurityException | IllegalArgumentException | JacksonException e) {
            throw new BadToken("not a token");
        }
    }

    /** The public key in the usual format (JWKS). With it, other services can check a token, but not write one. */
    public Map<String, Object> publicKeys() {
        RSAPublicKey key = (RSAPublicKey) keys.getPublic();
        return Map.of("keys", List.of(Map.of("kty", "RSA", "use", "sig", "alg", "RS256", "kid", keyId,
                "n", number(key.getModulus().toByteArray()), "e", number(key.getPublicExponent().toByteArray()))));
    }

    public long seconds() {
        return valid.toSeconds();
    }

    /** Java writes a zero byte in front of some numbers, the format doesn't allow it. */
    private static String number(byte[] bytes) {
        int start = bytes[0] == 0 ? 1 : 0;
        return ENCODE.encodeToString(Arrays.copyOfRange(bytes, start, bytes.length));
    }

    private String part(Map<String, Object> content) {
        return ENCODE.encodeToString(json.writeValueAsBytes(content));
    }

    public static class BadToken extends RuntimeException {
        BadToken(String reason) {
            super(reason);
        }
    }
}
