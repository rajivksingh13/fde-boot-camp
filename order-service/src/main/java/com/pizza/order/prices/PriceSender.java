package com.pizza.order.prices;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import com.pizza.order.RequestIdFilter;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Sends the changes that wait in the table. If Kafka is down, they stay there, and the next try is one second later.
 * If we stop between "send" and "mark as sent", the message goes out twice. That is harmless, because it has a version.
 */
@Component
@Profile("prices-kafka")
public class PriceSender {

    static final String TOPIC = "prices";

    private static final Logger log = LoggerFactory.getLogger(PriceSender.class);

    private final PriceRepository prices;
    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;
    private boolean down;

    public PriceSender(PriceRepository prices, KafkaTemplate<String, String> kafka, JsonMapper json) {
        this.prices = prices;
        this.kafka = kafka;
        this.json = json;
    }

    @Scheduled(fixedDelay = 1000)
    public void sendWaiting() {
        for (PriceRepository.Waiting waiting : prices.findWaiting()) {
            if (!send(waiting)) {
                return; // Kafka is down, so the others would fail too
            }
        }
    }

    private boolean send(PriceRepository.Waiting waiting) {
        PriceChange change = waiting.change();
        ProducerRecord<String, String> message = new ProducerRecord<>(TOPIC, change.key(), json.writeValueAsString(change));
        if (waiting.requestId() != null) {
            message.headers().add(RequestIdFilter.HEADER, waiting.requestId().getBytes(StandardCharsets.UTF_8));
            MDC.put(RequestIdFilter.KEY, waiting.requestId());
        }
        try {
            kafka.send(message).get(10, TimeUnit.SECONDS); // wait until Kafka has really stored it
            prices.markSent(change);
            log.info("Price of {} sent to Kafka, version {}", change.key(), change.version());
            down = false;
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            if (!down) { // once is enough, not every second
                log.warn("Kafka is not available. The price of {} waits: {}", change.key(), e.getMessage());
            }
            down = true;
            return false;
        } finally {
            MDC.remove(RequestIdFilter.KEY);
        }
    }
}
