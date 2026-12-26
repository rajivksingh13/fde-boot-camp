package com.pizza.order;

import java.util.List;

import com.pizza.order.login.Person;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The customer comes from the signed token, see TokenFilter. It is never a parameter that the caller can choose. */
@RestController
@RequestMapping("/v1/orders")
public class OrderController {

    private final OrderRepository orders;

    public OrderController(OrderRepository orders) {
        this.orders = orders;
    }

    @GetMapping
    public List<Order> myOrders(@RequestAttribute(Person.ATTRIBUTE) Person person) {
        return orders.findAll(person.id());
    }

    @GetMapping("/{id}")
    public Order one(@PathVariable("id") String id, @RequestAttribute(Person.ATTRIBUTE) Person person) {
        return orders.find(id, person.id()).orElseThrow(OrderNotFound::new);
    }

    /** The same answer for "does not exist" and "belongs to someone else", so we reveal nothing. */
    @ExceptionHandler(OrderNotFound.class)
    public ProblemDetail notFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No such order for this customer");
    }

    static class OrderNotFound extends RuntimeException {
    }
}
