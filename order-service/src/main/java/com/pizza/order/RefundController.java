package com.pizza.order;

import java.util.List;

import com.pizza.order.login.Person;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Customers ask for refunds, managers decide. The signed token says who is calling, and with which role. */
@RestController
public class RefundController {

    public record RefundRequest(String orderId) {
    }

    public record Decision(boolean approve) {
    }

    private final RefundService refunds;

    public RefundController(RefundService refunds) {
        this.refunds = refunds;
    }

    @PostMapping("/v1/refunds")
    public Refund request(@RequestBody RefundRequest body, @RequestAttribute(Person.ATTRIBUTE) Person person) {
        return refunds.request(body.orderId(), person.id()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No such order for this customer"));
    }

    @GetMapping("/v1/refunds")
    public List<Refund> mine(@RequestAttribute(Person.ATTRIBUTE) Person person) {
        return refunds.ofCustomer(person.id());
    }

    @GetMapping("/v1/staff/refunds")
    public List<Refund> pending(@RequestAttribute(Person.ATTRIBUTE) Person person) {
        return refunds.pending(person);
    }

    @PostMapping("/v1/staff/refunds/{id}/decision")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decide(@PathVariable("id") long id, @RequestBody Decision body, @RequestAttribute(Person.ATTRIBUTE) Person person) {
        if (!refunds.decide(id, body.approve(), person)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No such refund, or it is already decided");
        }
    }

    @ExceptionHandler(Person.NotAllowed.class)
    public ProblemDetail notAllowed() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Only a manager may do this");
    }
}
