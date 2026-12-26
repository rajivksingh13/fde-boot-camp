package com.pizza.assistant.login;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.Signature;
import java.time.Clock;
import java.util.Base64;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Checks a token (JWT) with the public key of the login. It can't write one, because it doesn't have the private key.
 * The same checks as in the order service. In a real project, Spring Security does this after three lines of settings.
 */
@Component
public class TokenReader {

    private static final Base64.Decoder DECODE = Base64.getUrlDecoder();

    private final Function<String, PublicKey> keys;
    private final Clock clock;
    private final JsonMapper json;

    @Autowired
    public TokenReader(LoginKeys keys, JsonMapper json) {
        this(keys::find, Clock.systemUTC(), json);
    }

    /** @param keys finds a public key by its ID, or returns null */
    public TokenReader(Function<String, PublicKey> keys, Clock clock, JsonMapper json) {
        this.keys = keys;
        this.clock = clock;
        this.json = json;
    }

    /** @throws BadToken if our login did not write this token, if somebody changed it, or if it is too old */
    public Person read(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3) {
                throw new BadToken("not a token");
            }
            PublicKey key = keys.apply(json.readTree(DECODE.decode(parts[0])).path("kid").asString());
            if (key == null) {
                throw new BadToken("unknown key");
            }
            // We decide the algorithm, not the token. Otherwise an attacker could write "alg": "none".
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initVerify(key);
            signature.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            if (!signature.verify(DECODE.decode(parts[2]))) {
                throw new BadToken("wrong signature");
            }
            JsonNode content = json.readTree(DECODE.decode(parts[1]));
            if (!"pizza-login".equals(content.path("iss").asString()) || !"pizza-apps".equals(content.path("aud").asString())) {
                throw new BadToken("made for somebody else");
            }
            if (content.path("exp").asLong() <= clock.instant().getEpochSecond()) {
                throw new BadToken("expired");
            }
            return new Person(content.path("sub").asString(), content.path("brand").asString(),
                    content.path("role").asString(), token);
        } catch (GeneralSecurityException | IllegalArgumentException | JacksonException e) {
            throw new BadToken("not a token");
        }
    }

    public static class BadToken extends RuntimeException {
        BadToken(String reason) {
            super(reason);
        }
    }
}
