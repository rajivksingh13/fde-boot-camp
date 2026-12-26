package com.pizza.assistant.orders;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.pizza.assistant.RequestIdFilter;
import com.pizza.assistant.login.Person;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Calls the order service over HTTP, with short timeouts. */
@Component
@Profile("tools-rest")
public class HttpOrderClient implements OrderClient {

    private final RestClient http;

    public HttpOrderClient(@Value("${assistant.order-service-url}") String url) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        factory.setReadTimeout(Duration.ofSeconds(3));
        this.http = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    @Override
    public Optional<Order> find(String id, Person person) {
        try {
            return Optional.ofNullable(http.get()
                    .uri("/v1/orders/{id}", id)
                    .headers(h -> identify(h, person))
                    .retrieve()
                    .body(Order.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new OrdersUnavailable(e);
        }
    }

    @Override
    public List<Order> findAll(Person person) {
        try {
            Order[] found = http.get()
                    .uri("/v1/orders")
                    .headers(h -> identify(h, person))
                    .retrieve()
                    .body(Order[].class);
            return found == null ? List.of() : List.of(found);
        } catch (RestClientException e) {
            throw new OrdersUnavailable(e);
        }
    }

    @Override
    public Optional<Refund> requestRefund(String orderId, Person person) {
        try {
            return Optional.ofNullable(http.post()
                    .uri("/v1/refunds")
                    .headers(h -> identify(h, person))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("orderId", orderId))
                    .retrieve()
                    .body(Refund.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new OrdersUnavailable(e);
        }
    }

    @Override
    public List<Refund> refunds(Person person) {
        try {
            Refund[] found = http.get()
                    .uri("/v1/refunds")
                    .headers(h -> identify(h, person))
                    .retrieve()
                    .body(Refund[].class);
            return found == null ? List.of() : List.of(found);
        } catch (RestClientException e) {
            throw new OrdersUnavailable(e);
        }
    }

    /** Sends the token on, so the order service checks for itself who is asking. The ID connects the logs of both services. */
    private static void identify(HttpHeaders headers, Person person) {
        headers.setBearerAuth(person.token());
        String requestId = MDC.get(RequestIdFilter.KEY);
        if (requestId != null) {
            headers.set(RequestIdFilter.HEADER, requestId);
        }
    }
}
