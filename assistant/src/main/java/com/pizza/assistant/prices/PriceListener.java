package com.pizza.assistant.prices;

import java.nio.charset.StandardCharsets;

import com.pizza.assistant.RequestIdFilter;
import com.pizza.assistant.ask.AnswerCache;
import com.pizza.assistant.brand.Brands;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * A price has changed: first correct the document, then forget the old answers. The other way round, somebody could
 * ask in between, and the old price would be in the cache again.
 */
@Component
@Profile("prices-kafka")
public class PriceListener {

    private static final Logger log = LoggerFactory.getLogger(PriceListener.class);
    private static final int HIGHEST = 5000;

    private final Brands brands;
    private final PriceStore prices;
    private final AnswerCache cache;
    private final JsonMapper json;

    public PriceListener(Brands brands, PriceStore prices, AnswerCache cache, JsonMapper json) {
        this.brands = brands;
        this.prices = prices;
        this.cache = cache;
        this.json = json;
    }

    /**
     * Members of one group share the messages. But each copy of the assistant has its own cache and needs every message,
     * so each copy is a group of its own. A new group starts at the first message, so it also gets what it has missed.
     */
    @KafkaListener(topics = "prices", groupId = "#{'assistant-' + T(java.util.UUID).randomUUID()}")
    public void receive(ConsumerRecord<String, String> message) {
        Header requestId = message.headers().lastHeader(RequestIdFilter.HEADER);
        if (requestId != null) {
            MDC.put(RequestIdFilter.KEY, new String(requestId.value(), StandardCharsets.UTF_8));
        }
        try {
            PriceChange change = read(message.value());
            if (change == null) {
                log.warn("Price message {} ignored, it doesn't follow the contract", message.offset());
                return;
            }
            int version = prices.save(change); // if this fails, KafkaConfig tries again
            if (version > change.version()) {
                log.info("Old price message ignored: {} ({}) version {}, we already have version {}",
                        change.item(), change.brand(), change.version(), version);
                return;
            }
            cache.forget(change.brand()); // also if the other copy was faster: our own cache still has the old answer
            log.info("New price: {} ({}) {} rupees, version {}", change.item(), change.brand(), change.priceInr(), change.version());
        } finally {
            MDC.remove(RequestIdFilter.KEY);
        }
    }

    /** @return null if the message is broken. To try it again would not help, and it would block all later prices. */
    private PriceChange read(String text) {
        try {
            PriceChange change = json.readValue(text, PriceChange.class);
            boolean valid = change != null && change.brand() != null && brands.ids().contains(change.brand())
                    && change.item() != null && change.priceInr() >= 1 && change.priceInr() <= HIGHEST && change.version() >= 1;
            return valid ? change : null;
        } catch (JacksonException | IllegalArgumentException e) {
            return null;
        }
    }
}
