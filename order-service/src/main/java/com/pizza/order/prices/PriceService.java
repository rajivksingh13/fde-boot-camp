package com.pizza.order.prices;

import java.util.List;

import com.pizza.order.RequestIdFilter;
import com.pizza.order.login.Person;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

/** Who may change a price, and to what. There is no tool for the AI that does this, and there must never be one. */
@Service
public class PriceService {

    static final int LOWEST = 1;
    static final int HIGHEST = 5000;

    private static final Logger log = LoggerFactory.getLogger(PriceService.class);

    private final PriceRepository prices;

    public PriceService(PriceRepository prices) {
        this.prices = prices;
    }

    /** Only for a manager, and only the prices of the own brand. */
    public List<Price> all(Person manager) {
        manager.mustBeManager();
        return prices.findAll(manager.brand());
    }

    /**
     * @return false if this brand has no such item
     * @throws WrongPrice if somebody has probably made a typing mistake
     */
    public boolean change(String item, int priceInr, Person manager) {
        manager.mustBeManager();
        if (priceInr < LOWEST || priceInr > HIGHEST) {
            throw new WrongPrice();
        }
        boolean done = prices.change(manager.brand(), item, priceInr, manager.id(), MDC.get(RequestIdFilter.KEY));
        if (done) {
            log.info("Price of {} ({}) changed to {} rupees by {}", item, manager.brand(), priceInr, manager.id());
        }
        return done;
    }

    public static class WrongPrice extends RuntimeException {
    }
}
