package com.pizza.order.login;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * A small stand-in for the login of the company. It lives in this service only so that you have one program less to
 * start. At a client, this package disappears, and the token comes from their login.
 */
@RestController
public class LoginController {

    public record SignIn(String person, String password) {
    }

    /** @param expiresIn seconds */
    public record SignedIn(String token, long expiresIn) {
    }

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    private final People people;
    private final Tokens tokens;

    public LoginController(People people, Tokens tokens) {
        this.people = people;
        this.tokens = tokens;
    }

    @PostMapping("/login")
    public SignedIn login(@RequestBody SignIn body) {
        Person person = people.check(body.person(), body.password()).orElseThrow(() -> {
            log.warn("Sign-in refused");
            return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong name or password");
        });
        log.info("Signed in: {}, {}", person.id(), person.role());
        return new SignedIn(tokens.write(person), tokens.seconds());
    }

    /** Public on purpose: the assistant uses this key to check tokens. */
    @GetMapping("/login/keys")
    public Map<String, Object> keys() {
        return tokens.publicKeys();
    }
}
