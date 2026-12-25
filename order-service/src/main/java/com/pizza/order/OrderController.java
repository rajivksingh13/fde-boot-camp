package com.pizza.order;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Day 1 only: the customer comes from the X-Customer header, which anybody could fake.
 * In step 7 (Day 3) a signed token (JWT) replaces this header.
 */
@RestController
@RequestMapping("/v1/orders")
public class OrderController {

    private final OrderRepository orders;

    public OrderController(OrderRepository orders) {
        this.orders = orders;
    }

    @GetMapping
    public List<Order> myOrders(@RequestHeader("X-Customer") String customer) {
        return orders.findAll(customer);
    }

    @GetMapping("/{id}")
    public Order one(@PathVariable("id") String id, @RequestHeader("X-Customer") String customer) {
        return orders.find(id, customer).orElseThrow(OrderNotFound::new);
    }

    /** The same answer for "does not exist" and "belongs to someone else", so we reveal nothing. */
    @ExceptionHandler(OrderNotFound.class)
    public ProblemDetail notFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No such order for this customer");
    }

    static class OrderNotFound extends RuntimeException {
    }
}
