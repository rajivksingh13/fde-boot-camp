package com.pizza.assistant.login;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Passes a sign-in on to the login, so that the chat page needs to know only one address. */
@RestController
public class LoginController {

    public record SignIn(String person, String password) {
    }

    private final LoginClient login;

    public LoginController(LoginClient login) {
        this.login = login;
    }

    @PostMapping("/login")
    public LoginClient.SignedIn signIn(@RequestBody SignIn body) {
        if (body.person() == null || body.password() == null) {
            throw new LoginClient.WrongPassword();
        }
        return login.signIn(body.person(), body.password());
    }

    @ExceptionHandler(LoginClient.WrongPassword.class)
    public ProblemDetail wrongPassword() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Wrong name or password");
    }

    @ExceptionHandler(LoginClient.LoginUnavailable.class)
    public ProblemDetail unavailable() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "The login is not available");
    }
}
