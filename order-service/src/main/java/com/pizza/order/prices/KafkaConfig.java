package com.pizza.order.prices;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Only with PRICES=kafka. Without it, the service starts without Kafka, and price changes wait in the table. */
@Configuration
@EnableScheduling
@Profile("prices-kafka")
public class KafkaConfig {

    /** "Compact" means: Kafka may forget old prices, but it always keeps the last one of each item. */
    @Bean
    NewTopic prices() {
        return TopicBuilder.name(PriceSender.TOPIC).partitions(1).replicas(1).compact().build();
    }
}
