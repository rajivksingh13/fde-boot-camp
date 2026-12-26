package com.pizza.assistant.login;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Talks to the login. In this training, the order service plays the login too. */
@Component
public class LoginClient {

    /** @param expiresIn seconds */
    public record SignedIn(String token, long expiresIn) {
    }

    /** One public key in the usual format (JWKS): "n" and "e" are the two numbers of an RSA key. */
    public record Key(String kid, String n, String e) {
    }

    private record Keys(List<Key> keys) {
    }

    private final RestClient http;

    public LoginClient(@Value("${assistant.login-url}") String url) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        factory.setReadTimeout(Duration.ofSeconds(3));
        this.http = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    /** @throws WrongPassword if the login refuses the name or the password */
    public SignedIn signIn(String person, String password) {
        try {
            return http.post().uri("/login").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("person", person, "password", password))
                    .retrieve().body(SignedIn.class);
        } catch (HttpClientErrorException e) {
            throw new WrongPassword();
        } catch (RestClientException e) {
            throw new LoginUnavailable(e);
        }
    }

    public List<Key> keys() {
        try {
            Keys found = http.get().uri("/login/keys").retrieve().body(Keys.class);
            return found == null ? List.of() : found.keys();
        } catch (RestClientException e) {
            throw new LoginUnavailable(e);
        }
    }

    public static class WrongPassword extends RuntimeException {
    }

    public static class LoginUnavailable extends RuntimeException {
        LoginUnavailable(Throwable cause) {
            super("The login is not available", cause);
        }
    }
}
