package com.pizza.assistant.complaints;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import com.pizza.assistant.RequestIdFilter;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Hands a complaint to Kafka. We say "we have it" only after Kafka has really stored it. */
@Component
@Profile("prices-kafka")
public class ComplaintSender {

    public static class NotTaken extends RuntimeException {
    }

    static final String TOPIC = "complaints";
    private static final Logger log = LoggerFactory.getLogger(ComplaintSender.class);

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;

    public ComplaintSender(KafkaTemplate<String, String> kafka, JsonMapper json) {
        this.kafka = kafka;
        this.json = json;
    }

    /** @throws NotTaken if Kafka doesn't answer; then the customer must know it */
    public void send(ComplaintMessage complaint) {
        ProducerRecord<String, String> message =
                new ProducerRecord<>(TOPIC, complaint.id(), json.writeValueAsString(complaint));
        String requestId = MDC.get(RequestIdFilter.KEY);
        if (requestId != null) {
            message.headers().add(RequestIdFilter.HEADER, requestId.getBytes(StandardCharsets.UTF_8));
        }
        try {
            kafka.send(message).get(10, TimeUnit.SECONDS);
            log.info("Complaint {} taken", complaint.id()); // never the text
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NotTaken();
        } catch (Exception e) {
            log.warn("Complaint not taken, Kafka doesn't answer: {}", e.getMessage());
            throw new NotTaken();
        }
    }
}
