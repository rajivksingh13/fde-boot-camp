package com.pizza.assistant.ask;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NumbersController {

    private final Numbers numbers;

    public NumbersController(Numbers numbers) {
        this.numbers = numbers;
    }

    @GetMapping("/v1/numbers")
    public Numbers.Report numbers() {
        return numbers.report();
    }
}
