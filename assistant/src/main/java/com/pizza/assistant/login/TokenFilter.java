package com.pizza.assistant.login;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Nobody can ask a question without a valid token. This happens before our own code, the cache or the AI sees anything. */
@Component
@Order(2) // after RequestIdFilter, so that a refused call is in the log too
public class TokenFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(TokenFilter.class);
    private static final String BEARER = "Bearer ";

    private final TokenReader tokens;

    public TokenFilter(TokenReader tokens) {
        this.tokens = tokens;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith("/v1/") || path.equals("/v1/numbers"); // the page Numbers needs no token
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        Person person;
        try {
            person = tokens.read(header != null && header.startsWith(BEARER) ? header.substring(BEARER.length()) : "");
        } catch (TokenReader.BadToken e) {
            log.warn("Refused, token: {}", e.getMessage()); // the reason, never the token itself
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            refuse(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized", "Please sign in");
            return;
        } catch (LoginClient.LoginUnavailable e) {
            log.warn("Can't check a token: {}", e.getMessage());
            refuse(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Service Unavailable", "The login is not available");
            return;
        }
        request.setAttribute(Person.ATTRIBUTE, person);
        chain.doFilter(request, response);
    }

    private static void refuse(HttpServletResponse response, int status, String title, String detail) throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.getWriter().write("{\"status\":%d,\"title\":\"%s\",\"detail\":\"%s\"}".formatted(status, title, detail));
    }
}
