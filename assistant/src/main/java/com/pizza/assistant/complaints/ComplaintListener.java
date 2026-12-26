package com.pizza.assistant.complaints;

import java.nio.charset.StandardCharsets;

import com.pizza.assistant.RequestIdFilter;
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
 * Sorts one complaint after the other. If both models or the database fail, it throws an exception, and Kafka gives us
 * the same complaint again a second later (see KafkaConfig in the package prices). The others wait, and nothing is lost.
 */
@Component
@Profile("prices-kafka")
public class ComplaintListener {

    private static final Logger log = LoggerFactory.getLogger(ComplaintListener.class);

    private final Brands brands;
    private final ComplaintSorter sorter;
    private final ComplaintStore complaints;
    private final JsonMapper json;

    public ComplaintListener(Brands brands, ComplaintSorter sorter, ComplaintStore complaints, JsonMapper json) {
        this.brands = brands;
        this.sorter = sorter;
        this.complaints = complaints;
        this.json = json;
    }

    /**
     * Here all copies of the assistant are ONE group, so they share the work. With prices, each copy is its own group.
     * We take only a few at a time: a slow model must not look like a reader that has died.
     */
    @KafkaListener(topics = ComplaintSender.TOPIC, groupId = "complaint-sorters", properties = "max.poll.records=5")
    public void receive(ConsumerRecord<String, String> message) {
        Header requestId = message.headers().lastHeader(RequestIdFilter.HEADER);
        if (requestId != null) {
            MDC.put(RequestIdFilter.KEY, new String(requestId.value(), StandardCharsets.UTF_8));
        }
        try {
            ComplaintMessage complaint = read(message.value());
            if (complaint == null) {
                log.warn("Complaint message {} ignored, it doesn't follow the contract", message.offset());
                return;
            }
            if (complaints.contains(complaint.id())) {
                log.info("Complaint {} arrived twice, it is already sorted", complaint.id());
                return; // before we ask the model, so it costs nothing
            }
            ComplaintSorter.Verdict verdict = sorter.sort(complaint.text());
            complaints.save(complaint, verdict);
            log.atInfo().addKeyValue("complaint", complaint.id()).addKeyValue("brand", complaint.brand())
                    .addKeyValue("urgency", verdict.urgency()).addKeyValue("sortedBy", verdict.sortedBy())
                    .addKeyValue("sure", verdict.sure()).addKeyValue("tokens", verdict.tokens())
                    .log("Complaint {} sorted by {}: {}", complaint.id(), verdict.sortedBy(), verdict.urgency());
        } finally {
            MDC.remove(RequestIdFilter.KEY);
        }
    }

    /** @return null if the message is broken. To try it again would not help, and all others would wait behind it. */
    private ComplaintMessage read(String text) {
        try {
            ComplaintMessage complaint = json.readValue(text, ComplaintMessage.class);
            boolean valid = complaint != null && isText(complaint.id()) && isText(complaint.customer()) && isText(complaint.text())
                    && complaint.brand() != null && brands.ids().contains(complaint.brand());
            return valid ? complaint : null;
        } catch (JacksonException | IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean isText(String value) {
        return value != null && !value.isBlank();
    }
}
