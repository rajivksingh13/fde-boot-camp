package com.pizza.order;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Customers ask for refunds, staff decide. X-Customer and X-Staff are stand-ins for a real login:
 * on Day 3 a signed token (JWT) with a role replaces both.
 */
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
    public Refund request(@RequestBody RefundRequest body, @RequestHeader("X-Customer") String customer) {
        return refunds.request(body.orderId(), customer).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No such order for this customer"));
    }

    @GetMapping("/v1/refunds")
    public List<Refund> mine(@RequestHeader("X-Customer") String customer) {
        return refunds.ofCustomer(customer);
    }

    @GetMapping("/v1/staff/refunds")
    public List<Refund> pending(@RequestHeader("X-Staff") String staff) {
        return refunds.pending(staff);
    }

    @PostMapping("/v1/staff/refunds/{id}/decision")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decide(@PathVariable("id") long id, @RequestBody Decision body, @RequestHeader("X-Staff") String staff) {
        if (!refunds.decide(id, body.approve(), staff)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No such refund, or it is already decided");
        }
    }

    @ExceptionHandler(Staff.UnknownStaff.class)
    public ProblemDetail unknownStaff() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "This person is not a manager");
    }
}
