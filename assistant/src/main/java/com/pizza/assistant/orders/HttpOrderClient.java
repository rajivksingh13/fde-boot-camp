package com.pizza.assistant.orders;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.pizza.assistant.RequestIdFilter;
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
    public Optional<Order> find(String id, String customer) {
        try {
            return Optional.ofNullable(http.get()
                    .uri("/v1/orders/{id}", id)
                    .headers(h -> identify(h, customer))
                    .retrieve()
                    .body(Order.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new OrdersUnavailable(e);
        }
    }

    @Override
    public List<Order> findAll(String customer) {
        try {
            Order[] found = http.get()
                    .uri("/v1/orders")
                    .headers(h -> identify(h, customer))
                    .retrieve()
                    .body(Order[].class);
            return found == null ? List.of() : List.of(found);
        } catch (RestClientException e) {
            throw new OrdersUnavailable(e);
        }
    }

    @Override
    public Optional<Refund> requestRefund(String orderId, String customer) {
        try {
            return Optional.ofNullable(http.post()
                    .uri("/v1/refunds")
                    .headers(h -> identify(h, customer))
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
    public List<Refund> refunds(String customer) {
        try {
            Refund[] found = http.get()
                    .uri("/v1/refunds")
                    .headers(h -> identify(h, customer))
                    .retrieve()
                    .body(Refund[].class);
            return found == null ? List.of() : List.of(found);
        } catch (RestClientException e) {
            throw new OrdersUnavailable(e);
        }
    }

    /** Sends who is asking, and the ID of the call, so that both logs can be connected. */
    private static void identify(HttpHeaders headers, String customer) {
        headers.set("X-Customer", customer);
        String requestId = MDC.get(RequestIdFilter.KEY);
        if (requestId != null) {
            headers.set(RequestIdFilter.HEADER, requestId);
        }
    }
}
