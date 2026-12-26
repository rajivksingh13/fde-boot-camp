package com.pizza.order.prices;

import java.util.List;

import com.pizza.order.login.Person;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The brand comes from the signed token, so a manager can't touch the prices of the other brand. */
@RestController
@RequestMapping("/v1/staff/prices")
public class PriceController {

    public record NewPrice(String item, int priceInr) {
    }

    private final PriceService prices;

    public PriceController(PriceService prices) {
        this.prices = prices;
    }

    @GetMapping
    public List<Price> all(@RequestAttribute(Person.ATTRIBUTE) Person person) {
        return prices.all(person);
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(@RequestBody NewPrice body, @RequestAttribute(Person.ATTRIBUTE) Person person) {
        if (!prices.change(body.item(), body.priceInr(), person)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such item for this brand");
        }
    }

    @ExceptionHandler(Person.NotAllowed.class)
    public ProblemDetail notAllowed() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Only a manager may do this");
    }

    @ExceptionHandler(PriceService.WrongPrice.class)
    public ProblemDetail wrongPrice() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "The price must be between " + PriceService.LOWEST + " and " + PriceService.HIGHEST + " rupees");
    }
}
