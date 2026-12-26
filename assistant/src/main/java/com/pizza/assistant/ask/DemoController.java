package com.pizza.assistant.ask;

import java.util.Locale;
import java.util.Map;

import com.pizza.assistant.model.Level;
import com.pizza.assistant.model.SafeModels;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Breaks a model, lets it invent a price or run in circles, to show what happens. Only for the training: never in production, and the gateway blocks it. */
@RestController
@ConditionalOnProperty("assistant.demo")
public class DemoController {

    public record Switch(boolean broken) {
    }

    public record Lies(boolean on) {
    }

    public record Loops(boolean on) {
    }

    private final SafeModels models;

    public DemoController(SafeModels models) {
        this.models = models;
    }

    @GetMapping("/demo/models")
    public Map<String, String> states() {
        return models.states();
    }

    @PostMapping("/demo/models/{level}")
    public Map<String, String> set(@PathVariable("level") String level, @RequestBody Switch body) {
        models.breakForDemo(Level.valueOf(level.toUpperCase(Locale.ROOT)), body.broken());
        return models.states();
    }

    @GetMapping("/demo/lies")
    public Lies lies() {
        return new Lies(models.liesForDemo());
    }

    @PostMapping("/demo/lies")
    public Lies setLies(@RequestBody Lies body) {
        models.lieForDemo(body.on());
        return lies();
    }

    @GetMapping("/demo/loops")
    public Loops loops() {
        return new Loops(models.loopsForDemo());
    }

    @PostMapping("/demo/loops")
    public Loops setLoops(@RequestBody Loops body) {
        models.loopForDemo(body.on());
        return loops();
    }
}
