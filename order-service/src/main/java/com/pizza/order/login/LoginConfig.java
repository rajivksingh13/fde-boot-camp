package com.pizza.order.login;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.json.JsonMapper;

/**
 * Creates the key at the first start and keeps it in our database, so tokens stay valid after a restart.
 * A real login keeps its private key in a vault, never in a table.
 */
@Configuration
public class LoginConfig {

    private record StoredKey(String id, byte[] privateKey, byte[] publicKey) {
    }

    @Bean
    Tokens tokens(JdbcClient db, People people, JsonMapper json) throws GeneralSecurityException {
        KeyPair created = newKeys();
        db.sql("INSERT INTO login_key (one, id, private_key, public_key) VALUES (1, :id, :private, :public) ON CONFLICT DO NOTHING")
                .param("id", UUID.randomUUID().toString().substring(0, 8))
                .param("private", created.getPrivate().getEncoded())
                .param("public", created.getPublic().getEncoded())
                .update();
        StoredKey key = db.sql("SELECT id, private_key, public_key FROM login_key")
                .query((row, number) -> new StoredKey(row.getString(1), row.getBytes(2), row.getBytes(3))).single();

        KeyFactory rsa = KeyFactory.getInstance("RSA");
        KeyPair keys = new KeyPair(rsa.generatePublic(new X509EncodedKeySpec(key.publicKey())),
                rsa.generatePrivate(new PKCS8EncodedKeySpec(key.privateKey())));
        return new Tokens(key.id(), keys, Duration.ofMinutes(people.minutes()), Clock.systemUTC(), json);
    }

    static KeyPair newKeys() throws GeneralSecurityException {
        KeyPairGenerator rsa = KeyPairGenerator.getInstance("RSA");
        rsa.initialize(2048);
        return rsa.generateKeyPair();
    }
}
