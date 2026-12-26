package com.pizza.assistant.prices;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/** For prices and complaints. */
@Configuration
@Profile("prices-kafka")
public class KafkaConfig {

    /** The database is away? Try again every second until it works. The default gives up, and the price or the complaint would be lost. */
    @Bean
    DefaultErrorHandler tryAgain() {
        return new DefaultErrorHandler(new FixedBackOff(1000, FixedBackOff.UNLIMITED_ATTEMPTS));
    }

    /** Two partitions, so that both copies of the assistant can sort at the same time. */
    @Bean
    NewTopic complaints() {
        return TopicBuilder.name("complaints").partitions(2).replicas(1).build();
    }
}
